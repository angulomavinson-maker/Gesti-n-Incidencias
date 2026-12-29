package com.example.Gestion.service;

import com.example.Gestion.dto.IncidenciaCreateDTO;
import com.example.Gestion.entity.HistorialEstado;
import com.example.Gestion.entity.Incidencia;
import com.example.Gestion.entity.Organizacion;
import com.example.Gestion.entity.TipoIncidencia;
import com.example.Gestion.entity.Ubicacion;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.repository.AsignacionRepository;
import com.example.Gestion.repository.HistorialEstadoRepository;
import com.example.Gestion.repository.IncidenciaRepository;
import com.example.Gestion.repository.TipoIncidenciaRepository;
import com.example.Gestion.repository.UbicacionRepository;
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
class IncidenciaServiceTest {

    @Mock
    private IncidenciaRepository incidenciaRepo;

    @Mock
    private TipoIncidenciaRepository tipoRepo;

    @Mock
    private UbicacionRepository ubicacionRepo;

    @Mock
    private HistorialEstadoRepository historialRepo;

    @Mock
    private AsignacionRepository asignacionRepo;

    @InjectMocks
    private IncidenciaService incidenciaService;

    @Test
    void calcularPrioridadEnEspacioNoCriticoMantienePrioridadBaseSinDependerDeTexto() {
        Organizacion org = new Organizacion("Hospital Central", Organizacion.Sector.SALUD, "#0ea5e9");
        // Incluso si el texto menciona "Laboratorio", esCritico=false no debe escalar
        Ubicacion noCritico = new Ubicacion("Torre A", "Piso 1", "Consultorio 104", "Laboratorio Administrativo", false, org);

        assertEquals(Incidencia.Prioridad.BAJA,
                incidenciaService.calcularPrioridad(new TipoIncidencia("Mobiliario", TipoIncidencia.Prioridad.BAJA), noCritico));
        assertEquals(Incidencia.Prioridad.MEDIA,
                incidenciaService.calcularPrioridad(new TipoIncidencia("Iluminación", TipoIncidencia.Prioridad.MEDIA), noCritico));
        assertEquals(Incidencia.Prioridad.ALTA,
                incidenciaService.calcularPrioridad(new TipoIncidencia("Eléctrica", TipoIncidencia.Prioridad.ALTA), noCritico));
        assertEquals(Incidencia.Prioridad.CRITICA,
                incidenciaService.calcularPrioridad(new TipoIncidencia("Oxígeno", TipoIncidencia.Prioridad.CRITICA), noCritico));
    }

    @Test
    void calcularPrioridadEnEspacioCriticoEscalaUnNivelParaCualquierSector() {
        Organizacion restaurante = new Organizacion("Restaurante Sabores", Organizacion.Sector.RESTAURANTE, "#f59e0b");
        Ubicacion cuartoFrio = new Ubicacion("Zona Almacén", "Sótano 1", "Cuarto Frío 1", "Refrigeración", true, restaurante);

        assertEquals(Incidencia.Prioridad.MEDIA,
                incidenciaService.calcularPrioridad(new TipoIncidencia("Sellos puerta", TipoIncidencia.Prioridad.BAJA), cuartoFrio));
        assertEquals(Incidencia.Prioridad.ALTA,
                incidenciaService.calcularPrioridad(new TipoIncidencia("Termostato", TipoIncidencia.Prioridad.MEDIA), cuartoFrio));
        assertEquals(Incidencia.Prioridad.CRITICA,
                incidenciaService.calcularPrioridad(new TipoIncidencia("Falla de refrigeración", TipoIncidencia.Prioridad.ALTA), cuartoFrio));
        assertEquals(Incidencia.Prioridad.CRITICA,
                incidenciaService.calcularPrioridad(new TipoIncidencia("Fuga de gas", TipoIncidencia.Prioridad.CRITICA), cuartoFrio));
    }

    @Test
    void crearIncidenciaCalculaPrioridadAsignaOrganizacionYRegistraHistorialInicial() {
        Organizacion hospital = new Organizacion("Hospital Central", Organizacion.Sector.SALUD, "#0ea5e9");
        hospital.setId(1);

        TipoIncidencia tipo = new TipoIncidencia("Falla monitor vital", TipoIncidencia.Prioridad.ALTA, hospital, null);
        tipo.setId(1);
        Ubicacion uci = new Ubicacion("Pabellón Norte", "Piso 3", "UCI Adultos", "Área Médica Crítica", true, hospital);
        uci.setId(2);
        Usuario reportante = new Usuario();
        reportante.setId(5);
        reportante.setNombre("Dra. Laura Méndez");
        reportante.setOrganizacion(hospital);

        IncidenciaCreateDTO dto = new IncidenciaCreateDTO();
        dto.setTipoId(1);
        dto.setUbicacionId(2);
        dto.setDescripcion("Monitor multiparámetro sin señal en cama 2");
        dto.setPrioridad(null);

        when(tipoRepo.findByIdAndOrganizacionId(1, 1)).thenReturn(Optional.of(tipo));
        when(ubicacionRepo.findByIdAndOrganizacionId(2, 1)).thenReturn(Optional.of(uci));
        when(incidenciaRepo.save(any(Incidencia.class))).thenAnswer(inv -> {
            Incidencia i = inv.getArgument(0);
            i.setId(100);
            return i;
        });

        Incidencia guardada = incidenciaService.crearIncidencia(dto, null, reportante);

        assertEquals(100, guardada.getId());
        assertEquals(hospital, guardada.getOrganizacion());
        assertEquals(Incidencia.EstadoIncidencia.REGISTRADA, guardada.getEstado());
        assertEquals(Incidencia.Prioridad.CRITICA, guardada.getPrioridad());

        ArgumentCaptor<HistorialEstado> historialCaptor = ArgumentCaptor.forClass(HistorialEstado.class);
        verify(historialRepo).save(historialCaptor.capture());
        assertNull(historialCaptor.getValue().getEstadoAnterior());
        assertEquals(Incidencia.EstadoIncidencia.REGISTRADA, historialCaptor.getValue().getEstadoNuevo());
    }

    @Test
    void rechazarUbicacionDeOtraOrganizacion() {
        Organizacion hospital = new Organizacion("Hospital Central", Organizacion.Sector.SALUD, "#0ea5e9");
        hospital.setId(1);
        TipoIncidencia tipoHospital = new TipoIncidencia("Falla monitor vital", TipoIncidencia.Prioridad.ALTA, hospital, null);
        tipoHospital.setId(1);

        Usuario reportanteHospital = new Usuario();
        reportanteHospital.setId(5);
        reportanteHospital.setOrganizacion(hospital);

        IncidenciaCreateDTO dto = new IncidenciaCreateDTO();
        dto.setTipoId(1);
        dto.setUbicacionId(99); // Pertenece a otra organización
        dto.setDescripcion("Intento cruzado entre organizaciones");

        when(tipoRepo.findByIdAndOrganizacionId(1, 1)).thenReturn(Optional.of(tipoHospital));
        when(ubicacionRepo.findByIdAndOrganizacionId(99, 1)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                incidenciaService.crearIncidencia(dto, null, reportanteHospital));
        verify(incidenciaRepo, never()).save(any());
    }
}
