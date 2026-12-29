package com.example.Gestion.repository;

import com.example.Gestion.entity.TipoIncidencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TipoIncidenciaRepository extends JpaRepository<TipoIncidencia, Integer> {

    List<TipoIncidencia> findByOrganizacionIdOrderByNombreAsc(Integer organizacionId);

    List<TipoIncidencia> findByOrganizacionIdAndPrioridadBase(Integer organizacionId, TipoIncidencia.Prioridad prioridad);

    Optional<TipoIncidencia> findByIdAndOrganizacionId(Integer id, Integer organizacionId);
}
