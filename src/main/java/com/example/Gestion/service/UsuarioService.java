package com.example.Gestion.service;

import com.example.Gestion.dto.UsuarioFormDTO;
import com.example.Gestion.entity.AreaAtencion;
import com.example.Gestion.entity.Rol;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.repository.AreaAtencionRepository;
import com.example.Gestion.repository.RolRepository;
import com.example.Gestion.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioService {

    private static final String ROL_ADMINISTRADOR = "ADMINISTRADOR";
    private static final String ROL_SUPER_ADMIN = "SUPER_ADMIN";

    private final UsuarioRepository usuarioRepo;
    private final RolRepository rolRepo;
    private final AreaAtencionRepository areaAtencionRepo;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepo,
                          RolRepository rolRepo,
                          AreaAtencionRepository areaAtencionRepo,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepo = usuarioRepo;
        this.rolRepo = rolRepo;
        this.areaAtencionRepo = areaAtencionRepo;
        this.passwordEncoder = passwordEncoder;
    }

    public Usuario buscarPorCorreo(String correo) {
        return usuarioRepo.findByCorreo(correo);
    }

    public Usuario buscarPorId(Integer id) {
        return usuarioRepo.findById(id).orElse(null);
    }

    public Page<Usuario> listarPaginado(Integer organizacionId, Pageable pageable) {
        return usuarioRepo.findByOrganizacionIdOrderByIdAsc(organizacionId, pageable);
    }

    public List<Rol> listarRoles(boolean incluirSuperAdmin) {
        List<Rol> todos = rolRepo.findAll();
        if (incluirSuperAdmin) {
            return todos;
        }
        return todos.stream()
                .filter(r -> !ROL_SUPER_ADMIN.equalsIgnoreCase(r.getNombre()))
                .toList();
    }

    public List<AreaAtencion> listarAreasAtencion(Integer organizacionId) {
        return areaAtencionRepo.findByOrganizacionIdOrderByNombreAsc(organizacionId);
    }

    public UsuarioFormDTO obtenerFormularioEdicion(Integer id, Integer organizacionId) {
        Usuario usuario = usuarioRepo.findByIdAndOrganizacionId(id, organizacionId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado en tu organización: #" + id));
        UsuarioFormDTO dto = new UsuarioFormDTO();
        dto.setId(usuario.getId());
        dto.setNombre(usuario.getNombre());
        dto.setDocumento(usuario.getDocumento());
        dto.setCorreo(usuario.getCorreo());
        dto.setClave("");
        dto.setRolId(usuario.getRol() != null ? usuario.getRol().getId() : null);
        dto.setAreaAtencionId(usuario.getAreaAtencion() != null ? usuario.getAreaAtencion().getId() : null);
        dto.setEstado(usuario.getEstado());
        return dto;
    }

    @Transactional
    public Usuario guardar(UsuarioFormDTO dto, Usuario administrador) {
        if (administrador == null || administrador.getOrganizacion() == null) {
            throw new IllegalStateException("No se pudo identificar la organización del administrador.");
        }
        Integer orgId = administrador.obtenerOrganizacionId();
        String correo = dto.getCorreo().trim();
        String documento = dto.getDocumento().trim();

        Usuario porCorreo = usuarioRepo.findByCorreo(correo);
        if (porCorreo != null && !porCorreo.getId().equals(dto.getId())) {
            throw new IllegalArgumentException("Ya existe un usuario con ese correo electrónico.");
        }

        Usuario porDocumento = usuarioRepo.findByDocumento(documento);
        if (porDocumento != null && !porDocumento.getId().equals(dto.getId())) {
            throw new IllegalArgumentException("Ya existe un usuario con ese número de documento.");
        }

        Rol rol = (dto.getRolId() != null) ? rolRepo.findById(dto.getRolId()).orElse(null) : null;
        if (rol == null) {
            throw new IllegalArgumentException("Debes seleccionar un rol válido.");
        }
        if (ROL_SUPER_ADMIN.equalsIgnoreCase(rol.getNombre()) && !administrador.isSuperAdmin()) {
            throw new IllegalStateException("No tienes permisos para asignar el rol SUPER_ADMIN.");
        }

        AreaAtencion areaAtencion = null;
        if (dto.getAreaAtencionId() != null && "TECNICO".equalsIgnoreCase(rol.getNombre())) {
            areaAtencion = areaAtencionRepo.findByIdAndOrganizacionId(dto.getAreaAtencionId(), orgId)
                    .orElseThrow(() -> new IllegalArgumentException("El área de atención seleccionada no pertenece a tu organización."));
        }

        if (dto.getId() != null) {
            Usuario existente = usuarioRepo.findByIdAndOrganizacionId(dto.getId(), orgId)
                    .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado en tu organización: #" + dto.getId()));

            boolean eraAdminActivo = existente.isAdministrador()
                    && existente.getEstado() == Usuario.EstadoUsuario.ACTIVO;
            boolean seguiraSiendoAdminActivo = ROL_ADMINISTRADOR.equalsIgnoreCase(rol.getNombre())
                    && dto.getEstado() == Usuario.EstadoUsuario.ACTIVO;

            if (eraAdminActivo && !seguiraSiendoAdminActivo) {
                validarNoEsUltimoAdministradorActivo(orgId);
            }

            existente.setNombre(dto.getNombre().trim());
            existente.setDocumento(documento);
            existente.setCorreo(correo);
            existente.setEstado(dto.getEstado());
            existente.setRol(rol);
            existente.setAreaAtencion(areaAtencion);
            if (dto.getClave() != null && !dto.getClave().isBlank()) {
                existente.setClaveHash(passwordEncoder.encode(dto.getClave()));
            }
            return usuarioRepo.save(existente);
        }

        if (dto.getClave() == null || dto.getClave().isBlank()) {
            throw new IllegalArgumentException("La contraseña es requerida para crear un usuario.");
        }

        Usuario nuevo = new Usuario();
        nuevo.setNombre(dto.getNombre().trim());
        nuevo.setDocumento(documento);
        nuevo.setCorreo(correo);
        nuevo.setEstado(dto.getEstado() != null ? dto.getEstado() : Usuario.EstadoUsuario.ACTIVO);
        nuevo.setRol(rol);
        nuevo.setOrganizacion(administrador.getOrganizacion());
        nuevo.setAreaAtencion(areaAtencion);
        nuevo.setClaveHash(passwordEncoder.encode(dto.getClave()));
        return usuarioRepo.save(nuevo);
    }

    @Transactional
    public Usuario desactivar(Integer id, Integer organizacionId) {
        Usuario usuario = usuarioRepo.findByIdAndOrganizacionId(id, organizacionId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado en tu organización: #" + id));

        if (usuario.isAdministrador() && usuario.getEstado() == Usuario.EstadoUsuario.ACTIVO) {
            validarNoEsUltimoAdministradorActivo(organizacionId);
        }

        usuario.setEstado(Usuario.EstadoUsuario.INACTIVO);
        return usuarioRepo.save(usuario);
    }

    @Transactional
    public Usuario activar(Integer id, Integer organizacionId) {
        Usuario usuario = usuarioRepo.findByIdAndOrganizacionId(id, organizacionId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado en tu organización: #" + id));
        usuario.setEstado(Usuario.EstadoUsuario.ACTIVO);
        return usuarioRepo.save(usuario);
    }

    private void validarNoEsUltimoAdministradorActivo(Integer organizacionId) {
        long adminsActivos = usuarioRepo.countByOrganizacionIdAndRolNombreAndEstado(
                organizacionId, ROL_ADMINISTRADOR, Usuario.EstadoUsuario.ACTIVO);
        if (adminsActivos <= 1) {
            throw new IllegalStateException("No se puede desactivar al último administrador activo de esta organización.");
        }
    }
}
