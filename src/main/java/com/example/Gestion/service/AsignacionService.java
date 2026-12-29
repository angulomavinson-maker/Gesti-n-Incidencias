package com.example.Gestion.service;

import com.example.Gestion.dto.AsignacionDTO;
import com.example.Gestion.entity.Asignacion;
import com.example.Gestion.entity.Incidencia;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.repository.AsignacionRepository;
import com.example.Gestion.repository.IncidenciaRepository;
import com.example.Gestion.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AsignacionService {

    private final AsignacionRepository asignacionRepo;
    private final IncidenciaRepository incidenciaRepo;
    private final UsuarioRepository usuarioRepo;
    private final EstadoService estadoService;

    public AsignacionService(AsignacionRepository asignacionRepo,
                             IncidenciaRepository incidenciaRepo,
                             UsuarioRepository usuarioRepo,
                             EstadoService estadoService) {
        this.asignacionRepo = asignacionRepo;
        this.incidenciaRepo = incidenciaRepo;
        this.usuarioRepo = usuarioRepo;
        this.estadoService = estadoService;
    }

    public Page<Incidencia> listarPendientes(Integer organizacionId, Pageable pageable) {
        return incidenciaRepo.findByOrganizacionIdAndEstadoOrderByFechaRegistroDesc(
                organizacionId, Incidencia.EstadoIncidencia.REGISTRADA, pageable);
    }

    public List<Usuario> listarTecnicosActivos(Integer organizacionId) {
        return usuarioRepo.findByOrganizacionIdAndRolNombreAndEstado(
                organizacionId, "TECNICO", Usuario.EstadoUsuario.ACTIVO);
    }

    @Transactional
    public Asignacion asignar(Integer idIncidencia, AsignacionDTO dto, Usuario admin) {
        if (admin == null || (!admin.isAdministrador() && !admin.isSuperAdmin())) {
            throw new IllegalStateException("Solo un administrador puede asignar incidencias.");
        }
        if (dto == null || dto.getIdTecnico() == null) {
            throw new IllegalArgumentException("Debe seleccionar un técnico válido.");
        }

        Integer orgId = admin.obtenerOrganizacionId();
        Incidencia incidencia = incidenciaRepo.findByIdAndOrganizacionId(idIncidencia, orgId)
                .orElseThrow(() -> new IllegalArgumentException("Incidencia no encontrada en tu organización: #" + idIncidencia));

        Usuario tecnico = usuarioRepo.findByIdAndOrganizacionId(dto.getIdTecnico(), orgId)
                .orElseThrow(() -> new IllegalArgumentException("El técnico seleccionado no pertenece a tu organización."));

        if (!tecnico.isTecnico() || tecnico.getEstado() != Usuario.EstadoUsuario.ACTIVO) {
            throw new IllegalArgumentException("El usuario seleccionado no es un técnico activo.");
        }

        List<Asignacion> previas = asignacionRepo.findByIncidenciaIdAndActivaTrue(idIncidencia);
        for (Asignacion previa : previas) {
            previa.setActiva(false);
            asignacionRepo.save(previa);
        }

        String observacionLimpia = (dto.getObservacion() != null && !dto.getObservacion().isBlank())
                ? dto.getObservacion().trim()
                : null;
        String obsHistorial = (observacionLimpia != null)
                ? "Asignada a " + tecnico.getNombre() + " - " + observacionLimpia
                : "Asignada a " + tecnico.getNombre();

        Incidencia actualizada = estadoService.cambiarEstado(
                incidencia.getId(),
                Incidencia.EstadoIncidencia.ASIGNADA,
                admin,
                obsHistorial);

        Asignacion asignacion = new Asignacion();
        asignacion.setIncidencia(actualizada);
        asignacion.setTecnico(tecnico);
        asignacion.setObservacion(observacionLimpia);
        asignacion.setActiva(true);
        return asignacionRepo.save(asignacion);
    }
}
