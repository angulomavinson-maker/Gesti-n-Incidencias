package com.example.Gestion.controller;

import com.example.Gestion.entity.Incidencia;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.service.IncidenciaService;
import com.example.Gestion.service.UsuarioService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class DashboardController {

    private final IncidenciaService incidenciaService;
    private final UsuarioService usuarioService;

    public DashboardController(IncidenciaService incidenciaService, UsuarioService usuarioService) {
        this.incidenciaService = incidenciaService;
        this.usuarioService = usuarioService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        Usuario usuario = usuarioService.buscarPorCorreo(userDetails.getUsername());
        model.addAttribute("usuario", usuario);

        if (usuario.isSuperAdmin()) {
            return "redirect:/superadmin/organizaciones";
        }

        Integer orgId = usuario.obtenerOrganizacionId();

        if (usuario.isAdministrador()) {
            List<Incidencia> todas = incidenciaService.listarTodas(orgId);
            int registradas = incidenciaService.listarPorEstado(orgId, Incidencia.EstadoIncidencia.REGISTRADA).size();
            int asignadas = incidenciaService.listarPorEstado(orgId, Incidencia.EstadoIncidencia.ASIGNADA).size();
            int enProceso = incidenciaService.listarPorEstado(orgId, Incidencia.EstadoIncidencia.EN_PROCESO).size();
            int resueltas = incidenciaService.listarPorEstado(orgId, Incidencia.EstadoIncidencia.RESUELTA).size();
            int cerradas = incidenciaService.listarPorEstado(orgId, Incidencia.EstadoIncidencia.CERRADA).size();

            model.addAttribute("totalIncidencias", todas.size());
            model.addAttribute("pendientes", registradas + asignadas);
            model.addAttribute("enProceso", enProceso);
            model.addAttribute("resueltas", resueltas + cerradas);
            model.addAttribute("incidencias", todas);
            model.addAttribute("actividadReciente", incidenciaService.listarActividadReciente(orgId));
            return "admin/dashboard";
        } else if (usuario.isTecnico()) {
            List<Incidencia> asignadas = incidenciaService.listarPorTecnicoYEstados(
                    usuario.getId(), orgId, List.of(Incidencia.EstadoIncidencia.ASIGNADA));
            List<Incidencia> enProceso = incidenciaService.listarPorTecnicoYEstados(
                    usuario.getId(), orgId, List.of(Incidencia.EstadoIncidencia.EN_PROCESO));
            List<Incidencia> resueltas = incidenciaService.listarPorTecnicoYEstados(
                    usuario.getId(), orgId, List.of(Incidencia.EstadoIncidencia.RESUELTA, Incidencia.EstadoIncidencia.CERRADA));
            List<Incidencia> activas = incidenciaService.listarPorTecnicoYEstados(
                    usuario.getId(), orgId, List.of(Incidencia.EstadoIncidencia.ASIGNADA, Incidencia.EstadoIncidencia.EN_PROCESO));
            model.addAttribute("asignadas", asignadas.size());
            model.addAttribute("enProceso", enProceso.size());
            model.addAttribute("resueltas", resueltas.size());
            model.addAttribute("incidencias", activas);
            return "tecnico/dashboard";
        } else {
            List<Incidencia> misLista = incidenciaService.listarPorReportante(usuario.getId(), orgId);
            long pendientes = misLista.stream()
                    .filter(i -> i.getEstado() == Incidencia.EstadoIncidencia.REGISTRADA
                            || i.getEstado() == Incidencia.EstadoIncidencia.ASIGNADA)
                    .count();
            long enProceso = misLista.stream()
                    .filter(i -> i.getEstado() == Incidencia.EstadoIncidencia.EN_PROCESO)
                    .count();
            long resueltas = misLista.stream()
                    .filter(i -> i.getEstado() == Incidencia.EstadoIncidencia.RESUELTA
                            || i.getEstado() == Incidencia.EstadoIncidencia.CERRADA)
                    .count();
            model.addAttribute("misIncidencias", misLista.size());
            model.addAttribute("pendientes", pendientes);
            model.addAttribute("enProceso", enProceso);
            model.addAttribute("resueltas", resueltas);
            model.addAttribute("incidencias", misLista);
            return "reportante/dashboard";
        }
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/login";
    }
}
