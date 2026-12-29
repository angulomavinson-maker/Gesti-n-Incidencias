package com.example.Gestion;

import com.example.Gestion.controller.IncidenciaController;
import com.example.Gestion.dto.IncidenciaCreateDTO;
import com.example.Gestion.entity.Incidencia;
import com.example.Gestion.entity.TipoIncidencia;
import com.example.Gestion.entity.Ubicacion;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.repository.IncidenciaRepository;
import com.example.Gestion.repository.TipoIncidenciaRepository;
import com.example.Gestion.repository.UbicacionRepository;
import com.example.Gestion.repository.UsuarioRepository;
import com.example.Gestion.service.IncidenciaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class IncidenciaFotoTests {

    @Autowired
    private IncidenciaController controller;

    @Autowired
    private IncidenciaService incidenciaService;

    @Autowired
    private IncidenciaRepository incidenciaRepo;

    @Autowired
    private TipoIncidenciaRepository tipoRepo;

    @Autowired
    private UbicacionRepository ubicacionRepo;

    @Autowired
    private UsuarioRepository usuarioRepo;

    @TempDir
    Path tempDir;

    private TipoIncidencia tipoHospital;
    private Ubicacion ubicacionHospital;
    private UserDetails reportanteHospital;
    private UserDetails tecnicoHospital;
    private UserDetails adminRestaurante;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(incidenciaService, "uploadDir", tempDir.toString());
        Usuario uHospital = usuarioRepo.findByCorreo("reportante@hospital.org");
        assertNotNull(uHospital);
        Integer orgHospitalId = uHospital.obtenerOrganizacionId();

        tipoHospital = tipoRepo.findByOrganizacionIdOrderByNombreAsc(orgHospitalId).stream().findFirst().orElseThrow();
        ubicacionHospital = ubicacionRepo.findByOrganizacionIdOrderByZonaAscNivelAscEspacioAsc(orgHospitalId).stream().findFirst().orElseThrow();

        reportanteHospital = User.withUsername("reportante@hospital.org").password("x").roles("REPORTANTE").build();
        tecnicoHospital = User.withUsername("tecnico@hospital.org").password("x").roles("TECNICO").build();
        adminRestaurante = User.withUsername("admin@restaurante.com").password("x").roles("ADMINISTRADOR").build();
    }

    @Test
    void guardarYVerFotoValidaConAislamientoMultiOrganizacion() throws Exception {
        byte[] contenido = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile foto = new MockMultipartFile("foto", "evidencia.png", "image/png", contenido);

        IncidenciaCreateDTO nueva = nuevaIncidencia("Falla de sensor con evidencia fotográfica");
        BindingResult bindingResult = new BeanPropertyBindingResult(nueva, "incidencia");
        Model model = new ExtendedModelMap();

        String vista = controller.guardar(nueva, bindingResult, foto, reportanteHospital, model);

        assertEquals("redirect:/incidencias/mis?creada=true", vista);
        Incidencia guardada = incidenciaRepo.findAll().stream()
                .max(Comparator.comparing(Incidencia::getId))
                .orElseThrow();
        assertNotNull(guardada.getFotoRuta());
        assertTrue(guardada.getFotoRuta().endsWith(".png"));
        assertTrue(Files.exists(tempDir.resolve(guardada.getFotoRuta())));

        // El reportante y el técnico del Hospital SÍ pueden ver la foto
        ResponseEntity<Resource> respuestaReportante = controller.verFoto(guardada.getId(), reportanteHospital);
        assertEquals(HttpStatus.OK, respuestaReportante.getStatusCode());
        assertEquals(MediaType.IMAGE_PNG, respuestaReportante.getHeaders().getContentType());
        assertArrayEquals(contenido, respuestaReportante.getBody().getInputStream().readAllBytes());

        ResponseEntity<Resource> respuestaTecnico = controller.verFoto(guardada.getId(), tecnicoHospital);
        assertEquals(HttpStatus.OK, respuestaTecnico.getStatusCode());

        // Incluso el Administrador de otra organización (Restaurante) recibe FORBIDDEN
        ResponseEntity<Resource> respuestaOtraOrg = controller.verFoto(guardada.getId(), adminRestaurante);
        assertEquals(HttpStatus.FORBIDDEN, respuestaOtraOrg.getStatusCode());
    }

    @Test
    void guardarSinFotoEsOpcional() {
        MockMultipartFile vacio = new MockMultipartFile("foto", "", "application/octet-stream", new byte[0]);
        IncidenciaCreateDTO nueva = nuevaIncidencia("Sin fotografía adjunta");
        BindingResult bindingResult = new BeanPropertyBindingResult(nueva, "incidencia");
        Model model = new ExtendedModelMap();

        String vista = controller.guardar(nueva, bindingResult, vacio, reportanteHospital, model);

        assertEquals("redirect:/incidencias/mis?creada=true", vista);
        Incidencia guardada = incidenciaRepo.findAll().stream()
                .max(Comparator.comparing(Incidencia::getId))
                .orElseThrow();
        assertNull(guardada.getFotoRuta());
    }

    @Test
    void rechazarArchivoNoImagen() throws Exception {
        long antes = incidenciaRepo.count();
        MockMultipartFile texto = new MockMultipartFile("foto", "notas.txt", "text/plain", "hola".getBytes());
        IncidenciaCreateDTO nueva = nuevaIncidencia("Intento con archivo de texto");
        BindingResult bindingResult = new BeanPropertyBindingResult(nueva, "incidencia");
        Model model = new ExtendedModelMap();

        String vista = controller.guardar(nueva, bindingResult, texto, reportanteHospital, model);

        assertEquals("incidencias/formulario", vista);
        assertNotNull(model.getAttribute("error"));
        assertEquals(antes, incidenciaRepo.count());
        try (var files = Files.list(tempDir)) {
            assertEquals(0, files.count());
        }
    }

    private IncidenciaCreateDTO nuevaIncidencia(String descripcion) {
        IncidenciaCreateDTO dto = new IncidenciaCreateDTO();
        dto.setTipoId(tipoHospital.getId());
        dto.setUbicacionId(ubicacionHospital.getId());
        dto.setDescripcion(descripcion);
        return dto;
    }
}
