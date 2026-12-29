package com.example.Gestion.controller;

import com.example.Gestion.entity.Incidencia;
import com.example.Gestion.entity.Reporte;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.service.ReporteService;
import com.example.Gestion.service.UsuarioService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/reportes")
public class ReporteController {

    private final ReporteService reporteService;
    private final UsuarioService usuarioService;

    public ReporteController(ReporteService reporteService, UsuarioService usuarioService) {
        this.reporteService = reporteService;
        this.usuarioService = usuarioService;
    }

    // CU07 - Listar reportes de la organización
    @GetMapping
    public String listar(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Usuario admin = usuarioService.buscarPorCorreo(userDetails.getUsername());
        model.addAttribute("reportes", reporteService.listarPorOrganizacion(admin.obtenerOrganizacionId()));
        return "admin/reportes";
    }

    // CU07 - Formulario para generar reporte
    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("reporte", new Reporte());
        return "admin/reporte-form";
    }

    // CU07 - Generar reporte
    @PostMapping("/guardar")
    public String guardar(@ModelAttribute Reporte reporte,
                          @AuthenticationPrincipal UserDetails userDetails,
                          Model model) {
        Usuario admin = usuarioService.buscarPorCorreo(userDetails.getUsername());
        try {
            Reporte guardado = reporteService.crearReporte(reporte, admin);
            return "redirect:/admin/reportes/" + guardado.getId();
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return "admin/reporte-form";
        }
    }

    // CU07 - Ver detalle y estadísticas del reporte generado
    @GetMapping("/{id}")
    public String ver(@PathVariable Integer id,
                      @AuthenticationPrincipal UserDetails userDetails,
                      Model model) {
        Usuario admin = usuarioService.buscarPorCorreo(userDetails.getUsername());
        Reporte reporte = reporteService.buscarPorId(id, admin.obtenerOrganizacionId());
        List<Incidencia> incidencias = reporteService.obtenerIncidenciasDelPeriodo(reporte);
        Map<String, Long> resumen = reporteService.construirResumen(reporte, incidencias);

        model.addAttribute("reporte", reporte);
        model.addAttribute("incidencias", incidencias);
        model.addAttribute("resumen", resumen);
        return "admin/reporte-detalle";
    }

    // CU07 - Exportar reporte a CSV
    @GetMapping("/{id}/exportar/csv")
    public ResponseEntity<byte[]> exportarCsv(@PathVariable Integer id,
                                              @AuthenticationPrincipal UserDetails userDetails) {
        Usuario admin = usuarioService.buscarPorCorreo(userDetails.getUsername());
        Reporte reporte = reporteService.buscarPorId(id, admin.obtenerOrganizacionId());
        byte[] contenidoCsv = reporteService.generarCsv(reporte);

        String nombreArchivo = "reporte-" + reporte.getId() + "-" + reporte.getTipo().toLowerCase() + ".csv";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment().filename(nombreArchivo).build());

        return ResponseEntity.ok()
                .headers(headers)
                .body(contenidoCsv);
    }
}
