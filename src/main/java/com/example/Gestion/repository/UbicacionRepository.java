package com.example.Gestion.repository;

import com.example.Gestion.entity.Ubicacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UbicacionRepository extends JpaRepository<Ubicacion, Integer> {

    List<Ubicacion> findByOrganizacionIdOrderByZonaAscNivelAscEspacioAsc(Integer organizacionId);

    List<Ubicacion> findByOrganizacionIdAndZona(Integer organizacionId, String zona);

    List<Ubicacion> findByOrganizacionIdAndTipoEspacio(Integer organizacionId, String tipoEspacio);

    Optional<Ubicacion> findByIdAndOrganizacionId(Integer id, Integer organizacionId);
}
