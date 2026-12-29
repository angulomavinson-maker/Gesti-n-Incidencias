package com.example.Gestion.service;

import com.example.Gestion.entity.Incidencia;
import com.example.Gestion.entity.Reporte;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.repository.IncidenciaRepository;
import com.example.Gestion.repository.ReporteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReporteService {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ReporteRepository reporteRepo;
    private final IncidenciaRepository incidenciaRepo;

    public ReporteService(ReporteRepository reporteRepo, IncidenciaRepository incidenciaRepo) {
        this.reporteRepo = reporteRepo;
        this.incidenciaRepo = incidenciaRepo;
    }

    public List<Reporte> listarPorOrganizacion(Integer organizacionId) {
        return reporteRepo.findByOrganizacionIdOrderByIdDesc(organizacionId);
    }

    public Reporte buscarPorId(Integer id, Integer organizacionId) {
        return reporteRepo.findByIdAndOrganizacionId(id, organizacionId)
                .orElseThrow(() -> new IllegalArgumentException("Reporte no encontrado en tu organización: #" + id));
    }

    @Transactional
    public Reporte crearReporte(Reporte reporte, Usuario administrador) {
        if (administrador == null || (!administrador.isAdministrador() && !administrador.isSuperAdmin())) {
            throw new IllegalStateException("Solo un administrador puede generar reportes.");
        }
        if (reporte.getTipo() == null || reporte.getTipo().isBlank()) {
            throw new IllegalArgumentException("Debe seleccionar un tipo de reporte.");
        }
        if (reporte.getFechaInicio() == null || reporte.getFechaFin() == null
                || reporte.getFechaFin().isBefore(reporte.getFechaInicio())) {
            throw new IllegalArgumentException("La fecha fin debe ser igual o posterior a la fecha inicio.");
        }
        reporte.setAdministrador(administrador);
        reporte.setOrganizacion(administrador.getOrganizacion());
        return reporteRepo.save(reporte);
    }

    public List<Incidencia> obtenerIncidenciasDelPeriodo(Reporte reporte) {
        Integer orgId = reporte.getOrganizacion().getId();
        return incidenciaRepo.findByOrganizacionIdAndFechaRegistroBetweenOrderByFechaRegistroDesc(
                orgId,
                reporte.getFechaInicio().atStartOfDay(),
                reporte.getFechaFin().atTime(LocalTime.MAX));
    }

    public Map<String, Long> construirResumen(Reporte reporte, List<Incidencia> incidencias) {
        Map<String, Long> resumen = new LinkedHashMap<>();
        for (Incidencia inc : incidencias) {
            String clave = switch (reporte.getTipo()) {
                case "POR_ESTADO" -> inc.getEstado().name();
                case "POR_TIPO" -> inc.getTipo().getNombre();
                case "POR_UBICACION" -> inc.getUbicacion().toString();
                case "POR_PRIORIDAD", "POR_TIEMPO" -> inc.getPrioridad().name();
                default -> inc.getEstado().name();
            };
            resumen.merge(clave, 1L, Long::sum);
        }
        return resumen;
    }

    public byte[] generarCsv(Reporte reporte) {
        List<Incidencia> incidencias = obtenerIncidenciasDelPeriodo(reporte);
        Map<String, Long> resumen = construirResumen(reporte, incidencias);

        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // BOM UTF-8 para compatibilidad con Excel
        sb.append("Organizacion,").append(escaparCsv(reporte.getOrganizacion() != null ? reporte.getOrganizacion().getNombre() : "")).append('\n');
        sb.append("Reporte,#").append(reporte.getId()).append('\n');
        sb.append("Tipo,").append(escaparCsv(reporte.getTipo())).append('\n');
        sb.append("Periodo,").append(reporte.getFechaInicio()).append(" a ").append(reporte.getFechaFin()).append('\n');
        sb.append("Total Incidencias,").append(incidencias.size()).append('\n');
        sb.append('\n');

        sb.append("RESUMEN ESTADISTICO\n");
        sb.append("Categoria,Cantidad\n");
        for (Map.Entry<String, Long> entry : resumen.entrySet()) {
            sb.append(escaparCsv(entry.getKey())).append(',').append(entry.getValue()).append('\n');
        }
        sb.append('\n');

        sb.append("DETALLE DE INCIDENCIAS\n");
        sb.append("ID,Descripcion,Tipo,Ubicacion,Reportante,Estado,Prioridad,Fecha Registro,Fecha Cierre\n");
        for (Incidencia inc : incidencias) {
            sb.append(inc.getId()).append(',')
              .append(escaparCsv(inc.getDescripcion())).append(',')
              .append(escaparCsv(inc.getTipo() != null ? inc.getTipo().getNombre() : "")).append(',')
              .append(escaparCsv(inc.getUbicacion() != null ? inc.getUbicacion().toString() : "")).append(',')
              .append(escaparCsv(inc.getReportante() != null ? inc.getReportante().getNombre() : "")).append(',')
              .append(escaparCsv(inc.getEstado() != null ? inc.getEstado().name() : "")).append(',')
              .append(escaparCsv(inc.getPrioridad() != null ? inc.getPrioridad().name() : "")).append(',')
              .append(escaparCsv(inc.getFechaRegistro() != null ? inc.getFechaRegistro().format(FORMATO_FECHA) : "")).append(',')
              .append(escaparCsv(inc.getFechaCierre() != null ? inc.getFechaCierre().format(FORMATO_FECHA) : ""))
              .append('\n');
        }

        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String escaparCsv(String valor) {
        if (valor == null) {
            return "";
        }
        String limpio = valor.replace("\r\n", " ").replace("\n", " ").replace("\r", " ");
        if (limpio.contains(",") || limpio.contains("\"") || limpio.contains(";")) {
            return "\"" + limpio.replace("\"", "\"\"") + "\"";
        }
        return limpio;
    }
}
