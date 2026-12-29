package com.example.Gestion.controller;

import com.example.Gestion.dto.AsignacionDTO;
import com.example.Gestion.entity.Incidencia;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.service.AsignacionService;
import com.example.Gestion.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/asignaciones")
public class AsignacionController {

    private static final int TAMANO_PAGINA_DEFECTO = 10;

    private final AsignacionService asignacionService;
    private final UsuarioService usuarioService;

    public AsignacionController(AsignacionService asignacionService,
                                UsuarioService usuarioService) {
        this.asignacionService = asignacionService;
        this.usuarioService = usuarioService;
    }

    // CU04 - Listar incidencias pendientes de la organización del administrador
    @GetMapping
    public String listarPendientes(@RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "10") int size,
                                   @AuthenticationPrincipal UserDetails userDetails,
                                   Model model) {
        int paginaSegura = Math.max(page, 0);
        int tamanoSeguro = (size < 1 || size > 50) ? TAMANO_PAGINA_DEFECTO : size;
        Usuario admin = usuarioService.buscarPorCorreo(userDetails.getUsername());
        Integer orgId = admin.obtenerOrganizacionId();
        Page<Incidencia> pagina = asignacionService.listarPendientes(orgId, PageRequest.of(paginaSegura, tamanoSeguro));

        model.addAttribute("pendientes", pagina.getContent());
        model.addAttribute("pagina", pagina);
        model.addAttribute("tecnicos", asignacionService.listarTecnicosActivos(orgId));
        return "admin/asignar";
    }

    // CU04 - Asignar incidencia a técnico de la misma organización
    @PostMapping("/{idIncidencia}/asignar")
    public String asignar(@PathVariable Integer idIncidencia,
                          @Valid @ModelAttribute AsignacionDTO asignacionDto,
                          BindingResult bindingResult,
                          @AuthenticationPrincipal UserDetails userDetails,
                          RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            String msg = bindingResult.getAllErrors().get(0).getDefaultMessage();
            redirectAttributes.addFlashAttribute("error", msg);
            return "redirect:/admin/asignaciones";
        }

        Usuario admin = usuarioService.buscarPorCorreo(userDetails.getUsername());
        asignacionService.asignar(idIncidencia, asignacionDto, admin);
        redirectAttributes.addFlashAttribute("exito", "Incidencia #" + idIncidencia + " asignada correctamente.");
        return "redirect:/admin/asignaciones";
    }
}
