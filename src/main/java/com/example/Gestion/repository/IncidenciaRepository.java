package com.example.Gestion.repository;

import com.example.Gestion.entity.Incidencia;
import com.example.Gestion.entity.TipoIncidencia;
import com.example.Gestion.entity.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface IncidenciaRepository extends JpaRepository<Incidencia, Integer> {

    Optional<Incidencia> findByIdAndOrganizacionId(Integer id, Integer organizacionId);

    List<Incidencia> findByReportante(Usuario reportante);

    List<Incidencia> findByOrganizacionIdAndEstado(Integer organizacionId, Incidencia.EstadoIncidencia estado);

    Page<Incidencia> findByOrganizacionIdAndEstadoOrderByFechaRegistroDesc(
            Integer organizacionId, Incidencia.EstadoIncidencia estado, Pageable pageable);

    List<Incidencia> findByOrganizacionIdOrderByFechaRegistroDesc(Integer organizacionId);

    Page<Incidencia> findByOrganizacionIdOrderByFechaRegistroDesc(Integer organizacionId, Pageable pageable);

    List<Incidencia> findByOrganizacionIdAndFechaRegistroBetweenOrderByFechaRegistroDesc(
            Integer organizacionId, LocalDateTime inicio, LocalDateTime fin);

    List<Incidencia> findByTipo(TipoIncidencia tipo);

    @Query("SELECT i FROM Incidencia i WHERE i.reportante.id = :idReportante AND i.organizacion.id = :orgId ORDER BY i.fechaRegistro DESC")
    List<Incidencia> findByReportanteIdAndOrganizacionId(@Param("idReportante") Integer idReportante, @Param("orgId") Integer orgId);

    @Query("SELECT i FROM Incidencia i WHERE i.reportante.id = :idReportante AND i.organizacion.id = :orgId ORDER BY i.fechaRegistro DESC")
    Page<Incidencia> findByReportanteIdAndOrganizacionId(@Param("idReportante") Integer idReportante, @Param("orgId") Integer orgId, Pageable pageable);

    @Query("SELECT DISTINCT a.incidencia FROM Asignacion a WHERE a.tecnico.id = :idTecnico AND a.incidencia.organizacion.id = :orgId AND a.activa = true AND a.incidencia.estado IN :estados ORDER BY a.incidencia.fechaRegistro DESC")
    List<Incidencia> findByTecnicoAsignadoAndOrganizacionIdAndEstadoIn(
            @Param("idTecnico") Integer idTecnico,
            @Param("orgId") Integer orgId,
            @Param("estados") List<Incidencia.EstadoIncidencia> estados);

    @Query(value = "SELECT DISTINCT a.incidencia FROM Asignacion a WHERE a.tecnico.id = :idTecnico AND a.incidencia.organizacion.id = :orgId AND a.activa = true AND a.incidencia.estado IN :estados ORDER BY a.incidencia.fechaRegistro DESC",
           countQuery = "SELECT COUNT(DISTINCT a.incidencia.id) FROM Asignacion a WHERE a.tecnico.id = :idTecnico AND a.incidencia.organizacion.id = :orgId AND a.activa = true AND a.incidencia.estado IN :estados")
    Page<Incidencia> findByTecnicoAsignadoAndOrganizacionIdAndEstadoIn(
            @Param("idTecnico") Integer idTecnico,
            @Param("orgId") Integer orgId,
            @Param("estados") List<Incidencia.EstadoIncidencia> estados,
            Pageable pageable);
}
