package com.example.Gestion.config;

import com.example.Gestion.entity.Organizacion;
import com.example.Gestion.entity.Usuario;
import com.example.Gestion.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAdvice {

    private final UsuarioService usuarioService;

    public GlobalModelAdvice(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @ModelAttribute("usuarioActual")
    public Usuario usuarioActual(Authentication authentication, HttpServletRequest request) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        Usuario usuario = usuarioService.buscarPorCorreo(authentication.getName());
        if (usuario != null && request != null) {
            HttpSession session = request.getSession(false);
            if (session != null && usuario.getOrganizacion() != null) {
                Organizacion org = usuario.getOrganizacion();
                session.setAttribute("organizacionId", org.getId());
                session.setAttribute("organizacionNombre", org.getNombre());
                session.setAttribute("organizacionSector", org.getSector().name());
                session.setAttribute("organizacionColor", org.getColorPrimario());
            }
        }
        return usuario;
    }

    @ModelAttribute("rutaActual")
    public String rutaActual(HttpServletRequest request) {
        return request != null ? request.getRequestURI() : "";
    }
}
