package com.example.Gestion.repository;

import com.example.Gestion.entity.Reporte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReporteRepository extends JpaRepository<Reporte, Integer> {

    List<Reporte> findByOrganizacionIdOrderByIdDesc(Integer organizacionId);

    Optional<Reporte> findByIdAndOrganizacionId(Integer id, Integer organizacionId);

    List<Reporte> findByAdministradorId(Integer administradorId);
}
