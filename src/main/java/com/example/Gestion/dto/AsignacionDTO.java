package com.example.Gestion.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AsignacionDTO {

    @NotNull(message = "Debe seleccionar un técnico responsable.")
    private Integer idTecnico;

    @Size(max = 255, message = "La observación no puede superar los 255 caracteres.")
    private String observacion;

    public Integer getIdTecnico() {
        return idTecnico;
    }

    public void setIdTecnico(Integer idTecnico) {
        this.idTecnico = idTecnico;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = observacion;
    }
}
