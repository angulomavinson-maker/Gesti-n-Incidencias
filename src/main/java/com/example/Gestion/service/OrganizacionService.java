package com.example.Gestion.service;

import com.example.Gestion.entity.Organizacion;
import com.example.Gestion.repository.OrganizacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OrganizacionService {

    private final OrganizacionRepository organizacionRepo;

    public OrganizacionService(OrganizacionRepository organizacionRepo) {
        this.organizacionRepo = organizacionRepo;
    }

    public List<Organizacion> listarTodas() {
        return organizacionRepo.findAllByOrderByIdAsc();
    }

    @Transactional
    public Organizacion crear(String nombre, Organizacion.Sector sector, String colorPrimario, String logoUrl) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la organización es obligatorio.");
        }
        String nombreLimpio = nombre.trim();
        if (organizacionRepo.findByNombre(nombreLimpio) != null) {
            throw new IllegalArgumentException("Ya existe una organización con el nombre: " + nombreLimpio);
        }
        Organizacion org = new Organizacion();
        org.setNombre(nombreLimpio);
        org.setSector(sector != null ? sector : Organizacion.Sector.OTRO);
        org.setColorPrimario((colorPrimario != null && !colorPrimario.isBlank()) ? colorPrimario.trim() : "#3b82f6");
        org.setLogoUrl((logoUrl != null && !logoUrl.isBlank()) ? logoUrl.trim() : null);
        org.setActiva(true);
        return organizacionRepo.save(org);
    }

    @Transactional
    public Organizacion cambiarEstado(Integer id, boolean activa) {
        Organizacion org = organizacionRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Organización no encontrada: #" + id));
        org.setActiva(activa);
        return organizacionRepo.save(org);
    }
}
