package com.example.Gestion.repository;

import com.example.Gestion.entity.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Usuario findByCorreo(String correo);

    Usuario findByDocumento(String documento);

    Optional<Usuario> findByIdAndOrganizacionId(Integer id, Integer organizacionId);

    List<Usuario> findByOrganizacionIdAndRolNombreAndEstado(Integer organizacionId, String rolNombre, Usuario.EstadoUsuario estado);

    long countByOrganizacionIdAndRolNombreAndEstado(Integer organizacionId, String rolNombre, Usuario.EstadoUsuario estado);

    Page<Usuario> findByOrganizacionIdOrderByIdAsc(Integer organizacionId, Pageable pageable);
}
