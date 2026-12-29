package com.example.Gestion.service;

import com.example.Gestion.entity.HistorialEstado;
import com.example.Gestion.entity.Incidencia;
import com.example.Gestion.entity.Incidencia.EstadoIncidencia;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.repository.AsignacionRepository;
import com.example.Gestion.repository.HistorialEstadoRepository;
import com.example.Gestion.repository.IncidenciaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class EstadoService {

    private static final Map<EstadoIncidencia, Set<EstadoIncidencia>> TRANSICIONES_VALIDAS = new EnumMap<>(EstadoIncidencia.class);

    static {
        TRANSICIONES_VALIDAS.put(EstadoIncidencia.REGISTRADA, Set.of(EstadoIncidencia.ASIGNADA));
        TRANSICIONES_VALIDAS.put(EstadoIncidencia.ASIGNADA, Set.of(EstadoIncidencia.EN_PROCESO));
        TRANSICIONES_VALIDAS.put(EstadoIncidencia.EN_PROCESO, Set.of(EstadoIncidencia.RESUELTA));
        TRANSICIONES_VALIDAS.put(EstadoIncidencia.RESUELTA, Set.of(EstadoIncidencia.CERRADA));
        TRANSICIONES_VALIDAS.put(EstadoIncidencia.CERRADA, Set.of());
    }

    private final IncidenciaRepository incidenciaRepo;
    private final HistorialEstadoRepository historialRepo;
    private final AsignacionRepository asignacionRepo;

    public EstadoService(IncidenciaRepository incidenciaRepo,
                         HistorialEstadoRepository historialRepo,
                         AsignacionRepository asignacionRepo) {
        this.incidenciaRepo = incidenciaRepo;
        this.historialRepo = historialRepo;
        this.asignacionRepo = asignacionRepo;
    }

    public boolean esTransicionValida(EstadoIncidencia actual, EstadoIncidencia nuevo) {
        if (actual == null || nuevo == null) {
            return false;
        }
        return TRANSICIONES_VALIDAS.getOrDefault(actual, Set.of()).contains(nuevo);
    }

    @Transactional
    public Incidencia cambiarEstado(Integer idIncidencia,
                                    EstadoIncidencia nuevoEstado,
                                    Usuario usuario,
                                    String observacion) {
        if (usuario == null) {
            throw new IllegalArgumentException("El usuario que realiza el cambio de estado es obligatorio.");
        }
        if (nuevoEstado == null) {
            throw new IllegalArgumentException("El nuevo estado es obligatorio.");
        }

        Incidencia incidencia = incidenciaRepo.findById(idIncidencia)
                .orElseThrow(() -> new IllegalArgumentException("Incidencia no encontrada: #" + idIncidencia));

        if (!usuario.isSuperAdmin() && incidencia.getOrganizacion() != null && usuario.getOrganizacion() != null
                && !Objects.equals(incidencia.getOrganizacion().getId(), usuario.obtenerOrganizacionId())) {
            throw new IllegalStateException("No tienes permiso para modificar incidencias de otra organización.");
        }

        EstadoIncidencia estadoActual = incidencia.getEstado();
        if (!esTransicionValida(estadoActual, nuevoEstado)) {
            throw new IllegalStateException(
                    "Transición de estado no válida: no es posible pasar de " + estadoActual + " a " + nuevoEstado + ".");
        }

        LocalDateTime ahora = LocalDateTime.now();

        HistorialEstado historial = new HistorialEstado();
        historial.setEstadoAnterior(estadoActual);
        historial.setEstadoNuevo(nuevoEstado);
        historial.setFecha(ahora);
        historial.setIncidencia(incidencia);
        historial.setUsuario(usuario);
        if (observacion != null && !observacion.isBlank()) {
            historial.setObservacion(observacion.trim());
        }
        historialRepo.save(historial);

        incidencia.setEstado(nuevoEstado);
        if (nuevoEstado == EstadoIncidencia.CERRADA) {
            incidencia.setFechaCierre(ahora);
        }

        return incidenciaRepo.save(incidencia);
    }

    @Transactional
    public Incidencia cambiarEstadoPorTecnico(Integer idIncidencia,
                                              EstadoIncidencia nuevoEstado,
                                              Usuario tecnico,
                                              String observacion) {
        if (tecnico == null || !tecnico.isTecnico()) {
            throw new IllegalStateException("Solo un técnico autenticado puede actualizar el estado de esta incidencia.");
        }
        boolean asignadaAlTecnico = asignacionRepo.existsByIncidenciaIdAndTecnicoIdAndActivaTrue(idIncidencia, tecnico.getId());
        if (!asignadaAlTecnico) {
            throw new IllegalStateException("La incidencia #" + idIncidencia + " no está asignada activamente a este técnico.");
        }
        if (nuevoEstado != EstadoIncidencia.EN_PROCESO && nuevoEstado != EstadoIncidencia.RESUELTA) {
            throw new IllegalStateException("El técnico únicamente puede cambiar el estado a EN_PROCESO o RESUELTA.");
        }
        return cambiarEstado(idIncidencia, nuevoEstado, tecnico, observacion);
    }

    @Transactional
    public Incidencia cerrarIncidencia(Integer idIncidencia, Usuario administrador) {
        if (administrador == null || (!administrador.isAdministrador() && !administrador.isSuperAdmin())) {
            throw new IllegalStateException("Solo un administrador puede cerrar una incidencia.");
        }
        return cambiarEstado(idIncidencia, EstadoIncidencia.CERRADA, administrador, "Incidencia cerrada por administración");
    }
}
