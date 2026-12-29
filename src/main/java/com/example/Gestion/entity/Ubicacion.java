package com.example.Gestion.entity;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "ubicacion")
public class Ubicacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ubicacion")
    private Integer id;

    @Column(name = "zona", length = 60, nullable = false)
    private String zona;

    @Column(name = "nivel", length = 40, nullable = false)
    private String nivel;

    @Column(name = "espacio", length = 60, nullable = false)
    private String espacio;

    @Column(name = "tipo_espacio", length = 60, nullable = false)
    private String tipoEspacio;

    @Column(name = "es_critico", nullable = false)
    private Boolean esCritico = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_organizacion", nullable = false)
    private Organizacion organizacion;

    @OneToMany(mappedBy = "ubicacion", fetch = FetchType.LAZY)
    private List<Incidencia> incidencias;

    public Ubicacion() {}

    public Ubicacion(String zona, String nivel, String espacio, String tipoEspacio, boolean esCritico, Organizacion organizacion) {
        this.zona = zona;
        this.nivel = nivel;
        this.espacio = espacio;
        this.tipoEspacio = tipoEspacio;
        this.esCritico = esCritico;
        this.organizacion = organizacion;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getZona() { return zona; }
    public void setZona(String zona) { this.zona = zona; }

    public String getNivel() { return nivel; }
    public void setNivel(String nivel) { this.nivel = nivel; }

    public String getEspacio() { return espacio; }
    public void setEspacio(String espacio) { this.espacio = espacio; }

    public String getTipoEspacio() { return tipoEspacio; }
    public void setTipoEspacio(String tipoEspacio) { this.tipoEspacio = tipoEspacio; }

    public Boolean getEsCritico() { return esCritico; }
    public void setEsCritico(Boolean esCritico) { this.esCritico = esCritico != null ? esCritico : false; }

    public boolean isEsCritico() { return Boolean.TRUE.equals(esCritico); }

    public Organizacion getOrganizacion() { return organizacion; }
    public void setOrganizacion(Organizacion organizacion) { this.organizacion = organizacion; }

    public List<Incidencia> getIncidencias() { return incidencias; }
    public void setIncidencias(List<Incidencia> incidencias) { this.incidencias = incidencias; }

    @Override
    public String toString() {
        return zona + " · " + nivel + " - " + espacio + " (" + tipoEspacio + ")";
    }
}
