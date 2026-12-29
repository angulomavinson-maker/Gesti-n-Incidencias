package com.example.Gestion.repository;

import com.example.Gestion.entity.Organizacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrganizacionRepository extends JpaRepository<Organizacion, Integer> {

    Organizacion findByNombre(String nombre);

    List<Organizacion> findByActivaTrueOrderByNombreAsc();

    List<Organizacion> findAllByOrderByIdAsc();
}
