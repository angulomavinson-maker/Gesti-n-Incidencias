package com.example.Gestion.entity;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "tipo_incidencia")
public class TipoIncidencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo")
    private Integer id;

    @Column(name = "nombre", length = 100, nullable = false)
    private String nombre;

    @Column(name = "prioridad_base", nullable = false)
    @Enumerated(EnumType.STRING)
    private Prioridad prioridadBase = Prioridad.MEDIA;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_organizacion", nullable = false)
    private Organizacion organizacion;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_area")
    private AreaAtencion areaAtencion;

    @OneToMany(mappedBy = "tipo", fetch = FetchType.LAZY)
    private List<Incidencia> incidencias;

    public TipoIncidencia() {}

    public TipoIncidencia(String nombre, Prioridad prioridadBase) {
        this.nombre = nombre;
        this.prioridadBase = prioridadBase;
    }

    public TipoIncidencia(String nombre, Prioridad prioridadBase, Organizacion organizacion, AreaAtencion areaAtencion) {
        this.nombre = nombre;
        this.prioridadBase = prioridadBase;
        this.organizacion = organizacion;
        this.areaAtencion = areaAtencion;
    }

    public enum Prioridad {
        BAJA, MEDIA, ALTA, CRITICA
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public Prioridad getPrioridadBase() { return prioridadBase; }
    public void setPrioridadBase(Prioridad prioridadBase) { this.prioridadBase = prioridadBase; }

    public Organizacion getOrganizacion() { return organizacion; }
    public void setOrganizacion(Organizacion organizacion) { this.organizacion = organizacion; }

    public AreaAtencion getAreaAtencion() { return areaAtencion; }
    public void setAreaAtencion(AreaAtencion areaAtencion) { this.areaAtencion = areaAtencion; }

    public List<Incidencia> getIncidencias() { return incidencias; }
    public void setIncidencias(List<Incidencia> incidencias) { this.incidencias = incidencias; }
}
