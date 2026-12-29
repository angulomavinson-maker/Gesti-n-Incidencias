package com.example.Gestion.controller;

import com.example.Gestion.dto.UsuarioFormDTO;
import com.example.Gestion.entity.Usuario;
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
@RequestMapping("/admin/usuarios")
public class UsuarioController {

    private static final int TAMANO_PAGINA_DEFECTO = 10;

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    // CU06 - Listar usuarios de la organización
    @GetMapping
    public String listar(@RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "10") int size,
                         @AuthenticationPrincipal UserDetails userDetails,
                         Model model) {
        int paginaSegura = Math.max(page, 0);
        int tamanoSeguro = (size < 1 || size > 50) ? TAMANO_PAGINA_DEFECTO : size;
        Usuario admin = usuarioService.buscarPorCorreo(userDetails.getUsername());
        Page<Usuario> pagina = usuarioService.listarPaginado(
                admin.obtenerOrganizacionId(), PageRequest.of(paginaSegura, tamanoSeguro));

        model.addAttribute("usuarios", pagina.getContent());
        model.addAttribute("pagina", pagina);
        return "admin/usuarios";
    }

    // CU06 - Crear usuario (formulario)
    @GetMapping("/nuevo")
    public String nuevo(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Usuario admin = usuarioService.buscarPorCorreo(userDetails.getUsername());
        model.addAttribute("usuario", new UsuarioFormDTO());
        model.addAttribute("roles", usuarioService.listarRoles(admin.isSuperAdmin()));
        model.addAttribute("areasAtencion", usuarioService.listarAreasAtencion(admin.obtenerOrganizacionId()));
        return "admin/usuario-form";
    }

    // CU06 - Editar usuario (formulario)
    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id,
                         @AuthenticationPrincipal UserDetails userDetails,
                         Model model) {
        Usuario admin = usuarioService.buscarPorCorreo(userDetails.getUsername());
        UsuarioFormDTO dto = usuarioService.obtenerFormularioEdicion(id, admin.obtenerOrganizacionId());
        model.addAttribute("usuario", dto);
        model.addAttribute("roles", usuarioService.listarRoles(admin.isSuperAdmin()));
        model.addAttribute("areasAtencion", usuarioService.listarAreasAtencion(admin.obtenerOrganizacionId()));
        return "admin/usuario-form";
    }

    // CU06 - Guardar usuario (crear o actualizar dentro de la organización)
    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("usuario") UsuarioFormDTO usuarioDto,
                          BindingResult bindingResult,
                          @AuthenticationPrincipal UserDetails userDetails,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        Usuario admin = usuarioService.buscarPorCorreo(userDetails.getUsername());
        if (bindingResult.hasErrors()) {
            model.addAttribute("error", "Por favor corrige los errores en el formulario.");
            model.addAttribute("roles", usuarioService.listarRoles(admin.isSuperAdmin()));
            model.addAttribute("areasAtencion", usuarioService.listarAreasAtencion(admin.obtenerOrganizacionId()));
            return "admin/usuario-form";
        }

        try {
            usuarioService.guardar(usuarioDto, admin);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("roles", usuarioService.listarRoles(admin.isSuperAdmin()));
            model.addAttribute("areasAtencion", usuarioService.listarAreasAtencion(admin.obtenerOrganizacionId()));
            return "admin/usuario-form";
        }

        redirectAttributes.addFlashAttribute("exito", "Usuario guardado correctamente.");
        return "redirect:/admin/usuarios";
    }

    // CU06 - Desactivar usuario
    @PostMapping("/{id}/desactivar")
    public String desactivar(@PathVariable Integer id,
                             @AuthenticationPrincipal UserDetails userDetails,
                             RedirectAttributes redirectAttributes) {
        Usuario admin = usuarioService.buscarPorCorreo(userDetails.getUsername());
        usuarioService.desactivar(id, admin.obtenerOrganizacionId());
        redirectAttributes.addFlashAttribute("exito", "Usuario desactivado correctamente.");
        return "redirect:/admin/usuarios";
    }

    // CU06 - Activar usuario
    @PostMapping("/{id}/activar")
    public String activar(@PathVariable Integer id,
                          @AuthenticationPrincipal UserDetails userDetails,
                          RedirectAttributes redirectAttributes) {
        Usuario admin = usuarioService.buscarPorCorreo(userDetails.getUsername());
        usuarioService.activar(id, admin.obtenerOrganizacionId());
        redirectAttributes.addFlashAttribute("exito", "Usuario activado correctamente.");
        return "redirect:/admin/usuarios";
    }
}
