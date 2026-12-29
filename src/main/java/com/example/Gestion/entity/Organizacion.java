package com.example.Gestion.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "organizacion")
public class Organizacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_organizacion")
    private Integer id;

    @Column(name = "nombre", length = 120, nullable = false, unique = true)
    private String nombre;

    @Column(name = "sector", length = 30, nullable = false)
    @Enumerated(EnumType.STRING)
    private Sector sector = Sector.OTRO;

    @Column(name = "logo_url", length = 255)
    private String logoUrl;

    @Column(name = "color_primario", length = 20)
    private String colorPrimario = "#3b82f6";

    @Column(name = "activa", nullable = false)
    private Boolean activa = true;

    public Organizacion() {}

    public Organizacion(String nombre, Sector sector, String colorPrimario) {
        this.nombre = nombre;
        this.sector = sector;
        this.colorPrimario = (colorPrimario != null && !colorPrimario.isBlank()) ? colorPrimario : "#3b82f6";
        this.activa = true;
    }

    public enum Sector {
        EDUCACION, SALUD, RESTAURANTE, HOTEL, OFICINA, RESIDENCIAL, OTRO
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public Sector getSector() { return sector; }
    public void setSector(Sector sector) { this.sector = sector; }

    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }

    public String getColorPrimario() { return colorPrimario; }
    public void setColorPrimario(String colorPrimario) { this.colorPrimario = colorPrimario; }

    public Boolean getActiva() { return activa; }
    public void setActiva(Boolean activa) { this.activa = activa; }

    public boolean isActiva() { return Boolean.TRUE.equals(activa); }
}
