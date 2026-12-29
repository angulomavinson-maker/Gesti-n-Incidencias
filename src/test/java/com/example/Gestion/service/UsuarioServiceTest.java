package com.example.Gestion.service;

import com.example.Gestion.dto.UsuarioFormDTO;
import com.example.Gestion.entity.Organizacion;
import com.example.Gestion.entity.Rol;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.repository.AreaAtencionRepository;
import com.example.Gestion.repository.RolRepository;
import com.example.Gestion.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepo;

    @Mock
    private RolRepository rolRepo;

    @Mock
    private AreaAtencionRepository areaAtencionRepo;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    private Organizacion orgHospital;
    private Usuario adminHospital;

    @BeforeEach
    void setUp() {
        orgHospital = new Organizacion("Hospital Central", Organizacion.Sector.SALUD, "#0ea5e9");
        orgHospital.setId(1);

        adminHospital = new Usuario();
        adminHospital.setId(1);
        adminHospital.setRol(new Rol("ADMINISTRADOR"));
        adminHospital.setEstado(Usuario.EstadoUsuario.ACTIVO);
        adminHospital.setOrganizacion(orgHospital);
    }

    @Test
    void impedirDesactivarUltimoAdministradorActivoDeLaOrganizacion() {
        when(usuarioRepo.findByIdAndOrganizacionId(1, 1)).thenReturn(Optional.of(adminHospital));
        when(usuarioRepo.countByOrganizacionIdAndRolNombreAndEstado(1, "ADMINISTRADOR", Usuario.EstadoUsuario.ACTIVO))
                .thenReturn(1L);

        assertThrows(IllegalStateException.class, () -> usuarioService.desactivar(1, 1));
        verify(usuarioRepo, never()).save(any());
    }

    @Test
    void permitirDesactivarAdministradorCuandoExistenOtrosActivosEnLaOrganizacion() {
        when(usuarioRepo.findByIdAndOrganizacionId(1, 1)).thenReturn(Optional.of(adminHospital));
        when(usuarioRepo.countByOrganizacionIdAndRolNombreAndEstado(1, "ADMINISTRADOR", Usuario.EstadoUsuario.ACTIVO))
                .thenReturn(2L);
        when(usuarioRepo.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario resultado = usuarioService.desactivar(1, 1);

        assertEquals(Usuario.EstadoUsuario.INACTIVO, resultado.getEstado());
        verify(usuarioRepo).save(adminHospital);
    }

    @Test
    void rechazarCorreoDuplicadoAlGuardar() {
        Usuario existente = new Usuario();
        existente.setId(99);
        existente.setCorreo("duplicado@hospital.org");

        UsuarioFormDTO dto = new UsuarioFormDTO();
        dto.setNombre("Nuevo Usuario");
        dto.setDocumento("12345678");
        dto.setCorreo("duplicado@hospital.org");
        dto.setClave("secreto123");
        dto.setRolId(1);
        dto.setEstado(Usuario.EstadoUsuario.ACTIVO);

        when(usuarioRepo.findByCorreo("duplicado@hospital.org")).thenReturn(existente);

        assertThrows(IllegalArgumentException.class, () -> usuarioService.guardar(dto, adminHospital));
        verify(usuarioRepo, never()).save(any());
    }

    @Test
    void rechazarDocumentoDuplicadoAlGuardar() {
        Usuario existente = new Usuario();
        existente.setId(88);
        existente.setDocumento("1000000001");

        UsuarioFormDTO dto = new UsuarioFormDTO();
        dto.setNombre("Otro Usuario");
        dto.setDocumento("1000000001");
        dto.setCorreo("nuevo@hospital.org");
        dto.setClave("secreto123");
        dto.setRolId(1);
        dto.setEstado(Usuario.EstadoUsuario.ACTIVO);

        when(usuarioRepo.findByCorreo("nuevo@hospital.org")).thenReturn(null);
        when(usuarioRepo.findByDocumento("1000000001")).thenReturn(existente);

        assertThrows(IllegalArgumentException.class, () -> usuarioService.guardar(dto, adminHospital));
        verify(usuarioRepo, never()).save(any());
    }
}
