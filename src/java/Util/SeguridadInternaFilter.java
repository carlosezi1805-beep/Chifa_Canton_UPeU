package Util;

import Model.Rol;
import Model.Usuario;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Filtro de seguridad para la ruta interna del sistema.
 * Basado en la misma idea del AdminFilter del proyecto de clase:
 * antes de mostrar una vista interna, se verifica sesión activa y rol permitido.
 */
@WebFilter(urlPatterns = {"/interno/*"})
public class SeguridadInternaFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        HttpSession session = req.getSession(false);

        String uri = req.getRequestURI();
        String contextPath = req.getContextPath();

        // El login interno debe quedar libre para poder iniciar sesión.
        if (uri.endsWith("/interno/login.html")) {
            if (session != null && session.getAttribute("idUsuario") != null) {
                String rol = obtenerRol(session);
                res.sendRedirect(contextPath + "/" + rutaPorRol(rol));
                return;
            }
            chain.doFilter(request, response);
            return;
        }

        // Si intenta entrar a cualquier otra vista interna sin sesión, vuelve al login.
        if (session == null || session.getAttribute("idUsuario") == null) {
            res.sendRedirect(contextPath + "/interno/login.html");
            return;
        }

        String rol = obtenerRol(session);

        // Verifica que el rol corresponda a la página solicitada.
        if (!rolPermitidoParaVista(uri, rol)) {
            res.sendRedirect(contextPath + "/" + rutaPorRol(rol));
            return;
        }

        chain.doFilter(request, response);
    }

    private String obtenerRol(HttpSession session) {
        Object rolSesion = session.getAttribute("rol");
        if (rolSesion != null) {
            return rolSesion.toString().toUpperCase();
        }

        // Compatibilidad con el estilo del proyecto del profesor, donde se guarda el objeto usuario.
        Object usuarioSesion = session.getAttribute("usuarioSesion");
        if (usuarioSesion instanceof Usuario) {
            Usuario usuario = (Usuario) usuarioSesion;
            Rol rol = usuario.getRol();
            if (rol != null) {
                return rol.name();
            }
        }

        return "";
    }

    private boolean rolPermitidoParaVista(String uri, String rol) {
        if (rol == null) {
            return false;
        }

        rol = rol.toUpperCase();

        // El administrador puede entrar a todos los paneles internos.
        if ("ADMINISTRADOR".equals(rol)) {
            return true;
        }

        if (uri.endsWith("/interno/admin.html")) {
            return false;
        }
        if (uri.endsWith("/interno/caja.html")) {
            return "CAJERO".equals(rol);
        }
        if (uri.endsWith("/interno/cocina.html")) {
            return "COCINA".equals(rol);
        }
        if (uri.endsWith("/interno/mesero.html")) {
            return "MESERO".equals(rol);
        }
        if (uri.endsWith("/interno/repartidor.html")) {
            return "REPARTIDOR".equals(rol);
        }
        if (uri.endsWith("/interno/sistemas.html")) {
            return "SISTEMAS".equals(rol);
        }

        // Cualquier otra ruta interna no se entrega si no está prevista.
        return false;
    }

    private String rutaPorRol(String rol) {
        if (rol == null) {
            return "interno/login.html";
        }

        switch (rol.toUpperCase()) {
            case "ADMINISTRADOR":
                return "interno/admin.html";
            case "CAJERO":
                return "interno/caja.html";
            case "COCINA":
                return "interno/cocina.html";
            case "MESERO":
                return "interno/mesero.html";
            case "REPARTIDOR":
                return "interno/repartidor.html";
            case "SISTEMAS":
                return "interno/sistemas.html";
            default:
                return "interno/login.html";
        }
    }
}
