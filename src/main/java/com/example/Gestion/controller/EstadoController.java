package com.example.Gestion.controller;

import com.example.Gestion.entity.Incidencia;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.service.EstadoService;
import com.example.Gestion.service.IncidenciaService;
import com.example.Gestion.service.UsuarioService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/tecnico")
public class EstadoController {

    private static final int TAMANO_PAGINA_DEFECTO = 10;

    private final EstadoService estadoService;
    private final IncidenciaService incidenciaService;
    private final UsuarioService usuarioService;

    public EstadoController(EstadoService estadoService,
                            IncidenciaService incidenciaService,
                            UsuarioService usuarioService) {
        this.estadoService = estadoService;
        this.incidenciaService = incidenciaService;
        this.usuarioService = usuarioService;
    }

    // CU05 - Listar incidencias asignadas al técnico autenticado (filtradas por organización)
    @GetMapping("/mis-incidencias")
    public String misIncidencias(@RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "10") int size,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 Model model) {
        int paginaSegura = Math.max(page, 0);
        int tamanoSeguro = (size < 1 || size > 50) ? TAMANO_PAGINA_DEFECTO : size;
        Usuario tecnico = usuarioService.buscarPorCorreo(userDetails.getUsername());
        Page<Incidencia> pagina = incidenciaService.listarAsignadasATecnico(
                tecnico.getId(),
                tecnico.obtenerOrganizacionId(),
                List.of(Incidencia.EstadoIncidencia.ASIGNADA, Incidencia.EstadoIncidencia.EN_PROCESO),
                PageRequest.of(paginaSegura, tamanoSeguro));

        model.addAttribute("incidencias", pagina.getContent());
        model.addAttribute("pagina", pagina);
        return "tecnico/mis-incidencias";
    }

    // CU05 - Cambiar estado de incidencia asignada al técnico
    @PostMapping("/incidencia/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id,
                                @RequestParam Incidencia.EstadoIncidencia nuevoEstado,
                                @RequestParam(required = false) String observacion,
                                @AuthenticationPrincipal UserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        Usuario tecnico = usuarioService.buscarPorCorreo(userDetails.getUsername());
        estadoService.cambiarEstadoPorTecnico(id, nuevoEstado, tecnico, observacion);
        redirectAttributes.addFlashAttribute("exito", "Estado de la incidencia #" + id + " actualizado a " + nuevoEstado + ".");
        return "redirect:/tecnico/mis-incidencias";
    }
}
