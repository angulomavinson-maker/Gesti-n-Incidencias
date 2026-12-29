package com.example.Gestion.dto;

import com.example.Gestion.entity.Incidencia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class IncidenciaCreateDTO {

    @NotNull(message = "Debe seleccionar un tipo de incidencia.")
    private Integer tipoId;

    @NotNull(message = "Debe seleccionar una ubicación.")
    private Integer ubicacionId;

    @NotBlank(message = "La descripción de la incidencia es obligatoria.")
    @Size(min = 5, max = 2000, message = "La descripción debe tener entre 5 y 2000 caracteres.")
    private String descripcion;

    private Incidencia.Prioridad prioridad;

    public Integer getTipoId() {
        return tipoId;
    }

    public void setTipoId(Integer tipoId) {
        this.tipoId = tipoId;
    }

    public Integer getUbicacionId() {
        return ubicacionId;
    }

    public void setUbicacionId(Integer ubicacionId) {
        this.ubicacionId = ubicacionId;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Incidencia.Prioridad getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(Incidencia.Prioridad prioridad) {
        this.prioridad = prioridad;
    }
}
