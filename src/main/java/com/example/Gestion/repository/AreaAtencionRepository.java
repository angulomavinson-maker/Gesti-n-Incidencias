package com.example.Gestion.repository;

import com.example.Gestion.entity.AreaAtencion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AreaAtencionRepository extends JpaRepository<AreaAtencion, Integer> {

    List<AreaAtencion> findByOrganizacionIdOrderByNombreAsc(Integer organizacionId);

    Optional<AreaAtencion> findByIdAndOrganizacionId(Integer id, Integer organizacionId);

    AreaAtencion findByNombreAndOrganizacionId(String nombre, Integer organizacionId);
}
