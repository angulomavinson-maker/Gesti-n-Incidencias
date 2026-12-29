package com.example.Gestion.controller;

import com.example.Gestion.dto.IncidenciaCreateDTO;
import com.example.Gestion.entity.Incidencia;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.service.EstadoService;
import com.example.Gestion.service.IncidenciaService;
import com.example.Gestion.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/incidencias")
public class IncidenciaController {

    private static final int TAMANO_PAGINA_DEFECTO = 10;

    private final IncidenciaService incidenciaService;
    private final EstadoService estadoService;
    private final UsuarioService usuarioService;

    public IncidenciaController(IncidenciaService incidenciaService,
                                EstadoService estadoService,
                                UsuarioService usuarioService) {
        this.incidenciaService = incidenciaService;
        this.estadoService = estadoService;
        this.usuarioService = usuarioService;
    }

    // CU02 - Registrar incidencia (formulario filtrado por organización)
    @GetMapping("/nueva")
    public String nueva(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Usuario usuario = usuarioService.buscarPorCorreo(userDetails.getUsername());
        Integer orgId = usuario.obtenerOrganizacionId();
        model.addAttribute("tipos", incidenciaService.listarTipos(orgId));
        model.addAttribute("ubicaciones", incidenciaService.listarUbicaciones(orgId));
        model.addAttribute("incidencia", new IncidenciaCreateDTO());
        return "incidencias/formulario";
    }

    // CU02 - Guardar incidencia
    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("incidencia") IncidenciaCreateDTO incidenciaDto,
                          BindingResult bindingResult,
                          @RequestParam(value = "foto", required = false) MultipartFile foto,
                          @AuthenticationPrincipal UserDetails userDetails,
                          Model model) {
        Usuario reportante = usuarioService.buscarPorCorreo(userDetails.getUsername());
        if (bindingResult.hasErrors()) {
            return devolverErrorFormulario(model, reportante.obtenerOrganizacionId(),
                    "Por favor corrige los errores en el formulario.");
        }

        try {
            incidenciaService.crearIncidencia(incidenciaDto, foto, reportante);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return devolverErrorFormulario(model, reportante.obtenerOrganizacionId(), ex.getMessage());
        }

        return "redirect:/incidencias/mis?creada=true";
    }

    private String devolverErrorFormulario(Model model, Integer orgId, String mensaje) {
        model.addAttribute("error", mensaje);
        model.addAttribute("tipos", incidenciaService.listarTipos(orgId));
        model.addAttribute("ubicaciones", incidenciaService.listarUbicaciones(orgId));
        return "incidencias/formulario";
    }

    // CU03 - Consultar incidencia (listado paginado por organización)
    @GetMapping
    public String listar(@RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "10") int size,
                         Model model,
                         @AuthenticationPrincipal UserDetails userDetails) {
        int paginaSegura = Math.max(page, 0);
        int tamanoSeguro = (size < 1 || size > 50) ? TAMANO_PAGINA_DEFECTO : size;
        Usuario usuario = usuarioService.buscarPorCorreo(userDetails.getUsername());
        Page<Incidencia> pagina = incidenciaService.listarParaUsuario(usuario, PageRequest.of(paginaSegura, tamanoSeguro));

        model.addAttribute("incidencias", pagina.getContent());
        model.addAttribute("pagina", pagina);
        return "incidencias/lista";
    }

    // CU03 - Ver detalle de una incidencia
    @GetMapping("/{id}")
    public String detalle(@PathVariable Integer id, Model model,
                          @AuthenticationPrincipal UserDetails userDetails) {
        Incidencia incidencia = incidenciaService.buscarPorId(id);
        if (incidencia == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Incidencia #" + id + " no encontrada.");
        }
        Usuario usuario = usuarioService.buscarPorCorreo(userDetails.getUsername());
        if (!incidenciaService.puedeVer(incidencia, usuario)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para ver esta incidencia.");
        }
        model.addAttribute("incidencia", incidencia);
        model.addAttribute("asignacionActiva", incidenciaService.obtenerAsignacionActiva(id));
        model.addAttribute("historiales", incidenciaService.obtenerHistorial(id));
        model.addAttribute("usuario", usuario);
        return "incidencias/detalle";
    }

    // Servir fotografía adjunta de la incidencia de forma autorizada
    @GetMapping("/{id}/foto")
    public ResponseEntity<Resource> verFoto(@PathVariable Integer id,
                                            @AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuario = usuarioService.buscarPorCorreo(userDetails.getUsername());
        return incidenciaService.obtenerFotoRespuesta(id, usuario);
    }

    // CU03 - Cerrar incidencia resuelta (solo Administrador)
    @PostMapping("/{id}/cerrar")
    public String cerrar(@PathVariable Integer id,
                         @AuthenticationPrincipal UserDetails userDetails,
                         RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioService.buscarPorCorreo(userDetails.getUsername());
        estadoService.cerrarIncidencia(id, usuario);
        redirectAttributes.addFlashAttribute("exito", "La incidencia #" + id + " fue cerrada correctamente.");
        return "redirect:/incidencias/" + id;
    }

    // CU08 / RF08 - Historial de reportes del usuario (paginado por organización)
    @GetMapping("/mis")
    public String misReportes(@RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "10") int size,
                              Model model,
                              @AuthenticationPrincipal UserDetails userDetails) {
        int paginaSegura = Math.max(page, 0);
        int tamanoSeguro = (size < 1 || size > 50) ? TAMANO_PAGINA_DEFECTO : size;
        Usuario usuario = usuarioService.buscarPorCorreo(userDetails.getUsername());
        Page<Incidencia> pagina = incidenciaService.listarMisReportes(
                usuario.getId(), usuario.obtenerOrganizacionId(), PageRequest.of(paginaSegura, tamanoSeguro));

        model.addAttribute("incidencias", pagina.getContent());
        model.addAttribute("pagina", pagina);
        return "incidencias/mis";
    }
}
