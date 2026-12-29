package com.example.Gestion.service;

import com.example.Gestion.dto.IncidenciaCreateDTO;
import com.example.Gestion.entity.Asignacion;
import com.example.Gestion.entity.HistorialEstado;
import com.example.Gestion.entity.Incidencia;
import com.example.Gestion.entity.TipoIncidencia;
import com.example.Gestion.entity.Ubicacion;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.repository.AsignacionRepository;
import com.example.Gestion.repository.HistorialEstadoRepository;
import com.example.Gestion.repository.IncidenciaRepository;
import com.example.Gestion.repository.TipoIncidenciaRepository;
import com.example.Gestion.repository.UbicacionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class IncidenciaService {

    private static final long MAX_FOTO_BYTES = 5L * 1024 * 1024;
    private static final Map<String, String> EXTENSIONES_IMAGEN = Map.of(
            "image/jpeg", ".jpg",
            "image/pjpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif"
    );

    private final IncidenciaRepository incidenciaRepo;
    private final TipoIncidenciaRepository tipoRepo;
    private final UbicacionRepository ubicacionRepo;
    private final HistorialEstadoRepository historialRepo;
    private final AsignacionRepository asignacionRepo;

    @Value("${app.upload.dir:uploads/incidencias}")
    private String uploadDir = "uploads/incidencias";

    public IncidenciaService(IncidenciaRepository incidenciaRepo,
                             TipoIncidenciaRepository tipoRepo,
                             UbicacionRepository ubicacionRepo,
                             HistorialEstadoRepository historialRepo,
                             AsignacionRepository asignacionRepo) {
        this.incidenciaRepo = incidenciaRepo;
        this.tipoRepo = tipoRepo;
        this.ubicacionRepo = ubicacionRepo;
        this.historialRepo = historialRepo;
        this.asignacionRepo = asignacionRepo;
    }

    /**
     * Regla dinámica de prioridad multi-sector:
     * si la ubicación está marcada con esCritico = true, escala la prioridad base un nivel.
     */
    public Incidencia.Prioridad calcularPrioridad(TipoIncidencia tipo, Ubicacion ubicacion) {
        Incidencia.Prioridad base = (tipo != null && tipo.getPrioridadBase() != null)
                ? Incidencia.Prioridad.valueOf(tipo.getPrioridadBase().name())
                : Incidencia.Prioridad.MEDIA;

        if (ubicacion != null && ubicacion.isEsCritico()) {
            return escalarPrioridad(base);
        }
        return base;
    }

    private Incidencia.Prioridad escalarPrioridad(Incidencia.Prioridad base) {
        return switch (base) {
            case BAJA -> Incidencia.Prioridad.MEDIA;
            case MEDIA -> Incidencia.Prioridad.ALTA;
            case ALTA, CRITICA -> Incidencia.Prioridad.CRITICA;
        };
    }

    @Transactional
    public Incidencia crearIncidencia(IncidenciaCreateDTO dto, MultipartFile foto, Usuario reportante) {
        if (reportante == null || reportante.getOrganizacion() == null) {
            throw new IllegalArgumentException("No se pudo identificar al usuario reportante o su organización.");
        }
        if (dto == null || dto.getTipoId() == null || dto.getUbicacionId() == null
                || dto.getDescripcion() == null || dto.getDescripcion().isBlank()) {
            throw new IllegalArgumentException("Por favor completa todos los campos requeridos.");
        }

        Integer orgId = reportante.obtenerOrganizacionId();
        TipoIncidencia tipo = tipoRepo.findByIdAndOrganizacionId(dto.getTipoId(), orgId)
                .orElseThrow(() -> new IllegalArgumentException("El tipo de incidencia seleccionado no pertenece a tu organización."));
        Ubicacion ubicacion = ubicacionRepo.findByIdAndOrganizacionId(dto.getUbicacionId(), orgId)
                .orElseThrow(() -> new IllegalArgumentException("La ubicación seleccionada no pertenece a tu organización."));

        String fotoGuardada = null;
        if (foto != null && !foto.isEmpty()) {
            String extension = obtenerExtensionValida(foto);
            if (extension == null) {
                throw new IllegalArgumentException("La fotografía debe ser una imagen válida (JPG, PNG, WEBP o GIF) de máximo 5 MB.");
            }
            try {
                fotoGuardada = almacenarFoto(foto, extension);
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo guardar la fotografía. Intenta nuevamente.", e);
            }
        }

        Incidencia incidencia = new Incidencia();
        incidencia.setDescripcion(dto.getDescripcion().trim());
        incidencia.setTipo(tipo);
        incidencia.setUbicacion(ubicacion);
        incidencia.setReportante(reportante);
        incidencia.setOrganizacion(reportante.getOrganizacion());
        incidencia.setEstado(Incidencia.EstadoIncidencia.REGISTRADA);
        incidencia.setFechaRegistro(LocalDateTime.now());
        incidencia.setFotoRuta(fotoGuardada);
        incidencia.setPrioridad(dto.getPrioridad() != null
                ? dto.getPrioridad()
                : calcularPrioridad(tipo, ubicacion));

        Incidencia guardada = incidenciaRepo.save(incidencia);

        HistorialEstado historial = new HistorialEstado();
        historial.setEstadoAnterior(null);
        historial.setEstadoNuevo(Incidencia.EstadoIncidencia.REGISTRADA);
        historial.setFecha(LocalDateTime.now());
        historial.setIncidencia(guardada);
        historial.setUsuario(reportante);
        historial.setObservacion("Incidencia registrada");
        historialRepo.save(historial);

        return guardada;
    }

    public List<TipoIncidencia> listarTipos(Integer organizacionId) {
        return tipoRepo.findByOrganizacionIdOrderByNombreAsc(organizacionId);
    }

    public List<Ubicacion> listarUbicaciones(Integer organizacionId) {
        return ubicacionRepo.findByOrganizacionIdOrderByZonaAscNivelAscEspacioAsc(organizacionId);
    }

    public Incidencia buscarPorId(Integer id) {
        return incidenciaRepo.findById(id).orElse(null);
    }

    public boolean puedeVer(Incidencia incidencia, Usuario usuario) {
        if (incidencia == null || usuario == null) {
            return false;
        }
        if (usuario.isSuperAdmin()) {
            return true;
        }
        Integer orgIncidencia = incidencia.getOrganizacion() != null ? incidencia.getOrganizacion().getId() : null;
        if (!Objects.equals(orgIncidencia, usuario.obtenerOrganizacionId())) {
            return false;
        }
        return usuario.isAdministrador()
                || usuario.isTecnico()
                || (incidencia.getReportante() != null && incidencia.getReportante().getId().equals(usuario.getId()));
    }

    public Page<Incidencia> listarParaUsuario(Usuario usuario, Pageable pageable) {
        Integer orgId = usuario.obtenerOrganizacionId();
        if (usuario.isAdministrador() || usuario.isTecnico() || usuario.isSuperAdmin()) {
            return incidenciaRepo.findByOrganizacionIdOrderByFechaRegistroDesc(orgId, pageable);
        }
        return incidenciaRepo.findByReportanteIdAndOrganizacionId(usuario.getId(), orgId, pageable);
    }

    public Page<Incidencia> listarMisReportes(Integer idReportante, Integer organizacionId, Pageable pageable) {
        return incidenciaRepo.findByReportanteIdAndOrganizacionId(idReportante, organizacionId, pageable);
    }

    public Page<Incidencia> listarAsignadasATecnico(Integer idTecnico,
                                                    Integer organizacionId,
                                                    List<Incidencia.EstadoIncidencia> estados,
                                                    Pageable pageable) {
        return incidenciaRepo.findByTecnicoAsignadoAndOrganizacionIdAndEstadoIn(idTecnico, organizacionId, estados, pageable);
    }

    public List<Incidencia> listarTodas(Integer organizacionId) {
        return incidenciaRepo.findByOrganizacionIdOrderByFechaRegistroDesc(organizacionId);
    }

    public List<Incidencia> listarPorEstado(Integer organizacionId, Incidencia.EstadoIncidencia estado) {
        return incidenciaRepo.findByOrganizacionIdAndEstado(organizacionId, estado);
    }

    public List<Incidencia> listarPorReportante(Integer idReportante, Integer organizacionId) {
        return incidenciaRepo.findByReportanteIdAndOrganizacionId(idReportante, organizacionId);
    }

    public List<Incidencia> listarPorTecnicoYEstados(Integer idTecnico,
                                                     Integer organizacionId,
                                                     List<Incidencia.EstadoIncidencia> estados) {
        return incidenciaRepo.findByTecnicoAsignadoAndOrganizacionIdAndEstadoIn(idTecnico, organizacionId, estados);
    }

    public Asignacion obtenerAsignacionActiva(Integer incidenciaId) {
        List<Asignacion> asignacionesActivas = asignacionRepo.findByIncidenciaIdAndActivaTrue(incidenciaId);
        return asignacionesActivas.isEmpty() ? null : asignacionesActivas.get(0);
    }

    public List<HistorialEstado> obtenerHistorial(Integer incidenciaId) {
        return historialRepo.findByIncidenciaIdOrderByFechaDesc(incidenciaId);
    }

    public List<HistorialEstado> listarActividadReciente(Integer organizacionId) {
        return historialRepo.findTop8ByIncidenciaOrganizacionIdOrderByFechaDesc(organizacionId);
    }

    public ResponseEntity<Resource> obtenerFotoRespuesta(Integer id, Usuario usuario) {
        Incidencia incidencia = incidenciaRepo.findById(id).orElse(null);
        if (incidencia == null || incidencia.getFotoRuta() == null || incidencia.getFotoRuta().isBlank()) {
            return ResponseEntity.notFound().build();
        }
        if (!puedeVer(incidencia, usuario)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        Path directorio = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path archivo = directorio.resolve(incidencia.getFotoRuta()).normalize();
        if (!archivo.startsWith(directorio) || !Files.exists(archivo) || !Files.isRegularFile(archivo)) {
            return ResponseEntity.notFound().build();
        }

        MediaType mediaType = resolverMediaType(archivo);
        return ResponseEntity.ok()
                .contentType(mediaType)
                .cacheControl(CacheControl.noCache())
                .body(new PathResource(archivo));
    }

    private String obtenerExtensionValida(MultipartFile foto) {
        if (foto.getSize() > MAX_FOTO_BYTES) {
            return null;
        }
        String contentType = foto.getContentType();
        if (contentType == null) {
            return null;
        }
        String normalizado = contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
        return EXTENSIONES_IMAGEN.get(normalizado);
    }

    private String almacenarFoto(MultipartFile foto, String extension) throws IOException {
        Path directorio = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(directorio);
        String nombreArchivo = UUID.randomUUID() + extension;
        Path destino = directorio.resolve(nombreArchivo).normalize();
        if (!destino.startsWith(directorio)) {
            throw new IOException("Ruta de destino inválida");
        }
        try (InputStream input = foto.getInputStream()) {
            Files.copy(input, destino, StandardCopyOption.REPLACE_EXISTING);
        }
        return nombreArchivo;
    }

    private MediaType resolverMediaType(Path archivo) {
        try {
            String probe = Files.probeContentType(archivo);
            if (probe != null) {
                return MediaType.parseMediaType(probe);
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
        String nombre = archivo.getFileName().toString().toLowerCase(Locale.ROOT);
        if (nombre.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (nombre.endsWith(".gif")) {
            return MediaType.IMAGE_GIF;
        }
        if (nombre.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }
        return MediaType.IMAGE_JPEG;
    }
}
