package com.example.Gestion.controller;

import com.example.Gestion.entity.Organizacion;
import com.example.Gestion.service.OrganizacionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/superadmin/organizaciones")
public class SuperAdminController {

    private final OrganizacionService organizacionService;

    public SuperAdminController(OrganizacionService organizacionService) {
        this.organizacionService = organizacionService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("organizaciones", organizacionService.listarTodas());
        model.addAttribute("sectores", Organizacion.Sector.values());
        return "superadmin/organizaciones";
    }

    @PostMapping("/guardar")
    public String crear(@RequestParam String nombre,
                        @RequestParam Organizacion.Sector sector,
                        @RequestParam(required = false) String colorPrimario,
                        @RequestParam(required = false) String logoUrl,
                        RedirectAttributes redirectAttributes) {
        try {
            organizacionService.crear(nombre, sector, colorPrimario, logoUrl);
            redirectAttributes.addFlashAttribute("exito", "Organización creada correctamente.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/superadmin/organizaciones";
    }

    @PostMapping("/{id}/activar")
    public String activar(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        organizacionService.cambiarEstado(id, true);
        redirectAttributes.addFlashAttribute("exito", "Organización activada correctamente.");
        return "redirect:/superadmin/organizaciones";
    }

    @PostMapping("/{id}/desactivar")
    public String desactivar(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        organizacionService.cambiarEstado(id, false);
        redirectAttributes.addFlashAttribute("exito", "Organización desactivada correctamente.");
        return "redirect:/superadmin/organizaciones";
    }
}
