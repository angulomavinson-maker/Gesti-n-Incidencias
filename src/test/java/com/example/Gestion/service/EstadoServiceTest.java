package com.example.Gestion.service;

import com.example.Gestion.entity.HistorialEstado;
import com.example.Gestion.entity.Incidencia;
import com.example.Gestion.entity.Incidencia.EstadoIncidencia;
import com.example.Gestion.entity.Rol;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.repository.AsignacionRepository;
import com.example.Gestion.repository.HistorialEstadoRepository;
import com.example.Gestion.repository.IncidenciaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EstadoServiceTest {

    @Mock
    private IncidenciaRepository incidenciaRepo;

    @Mock
    private HistorialEstadoRepository historialRepo;

    @Mock
    private AsignacionRepository asignacionRepo;

    @InjectMocks
    private EstadoService estadoService;

    private Usuario admin;
    private Usuario tecnico;

    @BeforeEach
    void setUp() {
        admin = new Usuario();
        admin.setId(1);
        admin.setNombre("Admin");
        admin.setRol(new Rol("ADMINISTRADOR"));

        tecnico = new Usuario();
        tecnico.setId(2);
        tecnico.setNombre("Técnico");
        tecnico.setRol(new Rol("TECNICO"));
    }

    @Test
    void transicionValidaRegistradaAAsignadaGuardaYCreaHistorial() {
        Incidencia incidencia = new Incidencia();
        incidencia.setId(10);
        incidencia.setEstado(EstadoIncidencia.REGISTRADA);

        when(incidenciaRepo.findById(10)).thenReturn(Optional.of(incidencia));
        when(incidenciaRepo.save(any(Incidencia.class))).thenAnswer(inv -> inv.getArgument(0));

        Incidencia resultado = estadoService.cambiarEstado(
                10, EstadoIncidencia.ASIGNADA, admin, "Asignada a técnico");

        assertEquals(EstadoIncidencia.ASIGNADA, resultado.getEstado());
        assertNull(resultado.getFechaCierre());

        ArgumentCaptor<HistorialEstado> historialCaptor = ArgumentCaptor.forClass(HistorialEstado.class);
        verify(historialRepo).save(historialCaptor.capture());
        HistorialEstado guardado = historialCaptor.getValue();
        assertEquals(EstadoIncidencia.REGISTRADA, guardado.getEstadoAnterior());
        assertEquals(EstadoIncidencia.ASIGNADA, guardado.getEstadoNuevo());
        assertEquals(admin, guardado.getUsuario());
        assertEquals("Asignada a técnico", guardado.getObservacion());
        assertNotNull(guardado.getFecha());
        verify(incidenciaRepo).save(incidencia);
    }

    @Test
    void transicionValidaResueltaACerradaRegistraFechaCierre() {
        Incidencia incidencia = new Incidencia();
        incidencia.setId(11);
        incidencia.setEstado(EstadoIncidencia.RESUELTA);

        when(incidenciaRepo.findById(11)).thenReturn(Optional.of(incidencia));
        when(incidenciaRepo.save(any(Incidencia.class))).thenAnswer(inv -> inv.getArgument(0));

        Incidencia resultado = estadoService.cerrarIncidencia(11, admin);

        assertEquals(EstadoIncidencia.CERRADA, resultado.getEstado());
        assertNotNull(resultado.getFechaCierre());
        verify(historialRepo).save(any(HistorialEstado.class));
        verify(incidenciaRepo).save(incidencia);
    }

    @Test
    void transicionInvalidaRegistradaACerradaLanzaIllegalStateException() {
        Incidencia incidencia = new Incidencia();
        incidencia.setId(12);
        incidencia.setEstado(EstadoIncidencia.REGISTRADA);

        when(incidenciaRepo.findById(12)).thenReturn(Optional.of(incidencia));

        assertThrows(IllegalStateException.class, () ->
                estadoService.cambiarEstado(12, EstadoIncidencia.CERRADA, admin, "Intento inválido"));

        verify(historialRepo, never()).save(any());
        verify(incidenciaRepo, never()).save(any());
    }

    @Test
    void incidenciaCerradaNoPermiteMasTransiciones() {
        Incidencia incidencia = new Incidencia();
        incidencia.setId(13);
        incidencia.setEstado(EstadoIncidencia.CERRADA);

        when(incidenciaRepo.findById(13)).thenReturn(Optional.of(incidencia));

        assertThrows(IllegalStateException.class, () ->
                estadoService.cambiarEstado(13, EstadoIncidencia.EN_PROCESO, admin, "Reabrir"));

        verify(historialRepo, never()).save(any());
        verify(incidenciaRepo, never()).save(any());
    }

    @Test
    void tecnicoNoAsignadoNoPuedeActualizarEstado() {
        when(asignacionRepo.existsByIncidenciaIdAndTecnicoIdAndActivaTrue(14, 2)).thenReturn(false);

        assertThrows(IllegalStateException.class, () ->
                estadoService.cambiarEstadoPorTecnico(14, EstadoIncidencia.EN_PROCESO, tecnico, "Trabajando"));

        verify(incidenciaRepo, never()).save(any());
    }
}
