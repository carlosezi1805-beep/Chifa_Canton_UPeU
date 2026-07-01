package Controllers;

import Dao.UsuarioDaoImpl;
import Interface.IUsuario;
import Model.EstadoUsuario;
import Model.Rol;
import Model.Usuario;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

@WebServlet(name = "UsuarioController", urlPatterns = {"/UsuarioController"})
public class UsuarioController extends HttpServlet {

    private final IUsuario uDao = new UsuarioDaoImpl();
    private final Gson gson = new Gson();

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        JsonObject jsonResponse = new JsonObject();

        try (PrintWriter out = response.getWriter()) {

            if (!esAdministrador(request)) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                jsonResponse.addProperty("success", false);
                jsonResponse.addProperty("message", "Acceso denegado. Solo el administrador puede gestionar usuarios.");
                out.print(gson.toJson(jsonResponse));
                return;
            }

            String action = request.getParameter("action");
            if (action == null) {
                jsonResponse.addProperty("success", false);
                jsonResponse.addProperty("message", "No se envió ninguna acción");
                out.print(gson.toJson(jsonResponse));
                return;
            }

            switch (action) {
                case "listar": {
                    List<Usuario> usuarios = uDao.listar();
                    for (Usuario u : usuarios) {
                        u.setContrasena(null);
                    }
                    out.print(gson.toJson(usuarios));
                    return;
                }

                case "registrar": {
                    String validacion = validarUsuario(request, true);
                    if (validacion != null) {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", validacion);
                        break;
                    }

                    Usuario usuario = new Usuario();
                    usuario.setIdUsuario(0);
                    usuario.setNombresCompletos(request.getParameter("nombresCompletos").trim());
                    usuario.setNombreUsuario(request.getParameter("nombreUsuario").trim());
                    usuario.setContrasena(request.getParameter("contrasena").trim());
                    usuario.setRol(Rol.valueOf(request.getParameter("rol").trim().toUpperCase()));
                    usuario.setEstado(EstadoUsuario.valueOf(request.getParameter("estado").trim().toUpperCase()));

                    boolean ok = uDao.registrar(usuario);
                    jsonResponse.addProperty("success", ok);
                    jsonResponse.addProperty("message", ok ? "Usuario registrado correctamente" : "No se pudo registrar el usuario. Revisa si el usuario ya existe.");
                    break;
                }

                case "actualizar": {
                    String validacion = validarUsuario(request, false);
                    if (validacion != null) {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", validacion);
                        break;
                    }

                    int idUsuario = Integer.parseInt(request.getParameter("idUsuario"));
                    Usuario existente = uDao.buscarPorId(idUsuario);

                    if (existente == null) {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Usuario no encontrado");
                        break;
                    }

                    String nuevaContrasena = request.getParameter("contrasena");
                    existente.setNombresCompletos(request.getParameter("nombresCompletos").trim());
                    existente.setNombreUsuario(request.getParameter("nombreUsuario").trim());
                    existente.setRol(Rol.valueOf(request.getParameter("rol").trim().toUpperCase()));
                    existente.setEstado(EstadoUsuario.valueOf(request.getParameter("estado").trim().toUpperCase()));

                    if (nuevaContrasena != null && !nuevaContrasena.trim().equals("")) {
                        if (nuevaContrasena.trim().length() < 6) {
                            jsonResponse.addProperty("success", false);
                            jsonResponse.addProperty("message", "La nueva contraseña debe tener mínimo 6 caracteres.");
                            break;
                        }
                        existente.setContrasena(nuevaContrasena.trim());
                    }

                    boolean ok = uDao.actualizar(existente);
                    jsonResponse.addProperty("success", ok);
                    jsonResponse.addProperty("message", ok ? "Usuario actualizado correctamente" : "No se pudo actualizar el usuario");
                    break;
                }

                case "cambiarEstado": {
                    int idUsuario = Integer.parseInt(request.getParameter("idUsuario"));
                    Usuario existente = uDao.buscarPorId(idUsuario);

                    if (existente == null) {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Usuario no encontrado");
                        break;
                    }

                    if (esMismoUsuario(request, idUsuario)) {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "No puedes desactivar tu propia cuenta mientras estás conectado.");
                        break;
                    }

                    existente.setEstado(existente.getEstado() == EstadoUsuario.ACTIVO ? EstadoUsuario.INACTIVO : EstadoUsuario.ACTIVO);
                    boolean ok = uDao.actualizar(existente);
                    jsonResponse.addProperty("success", ok);
                    jsonResponse.addProperty("message", ok ? "Estado actualizado correctamente" : "No se pudo actualizar el estado");
                    break;
                }

                default:
                    jsonResponse.addProperty("success", false);
                    jsonResponse.addProperty("message", "Acción no reconocida");
                    break;
            }

            out.print(gson.toJson(jsonResponse));

        } catch (Exception e) {
            jsonResponse.addProperty("success", false);
            jsonResponse.addProperty("message", e.getMessage());
            response.getWriter().print(gson.toJson(jsonResponse));
        }
    }

    private boolean esAdministrador(HttpServletRequest request) {
        HttpSession sesion = request.getSession(false);
        if (sesion == null) {
            return false;
        }
        Object rol = sesion.getAttribute("rol");
        return rol != null && "ADMINISTRADOR".equalsIgnoreCase(rol.toString());
    }

    private boolean esMismoUsuario(HttpServletRequest request, int idUsuario) {
        HttpSession sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("idUsuario") == null) {
            return false;
        }
        return Integer.parseInt(sesion.getAttribute("idUsuario").toString()) == idUsuario;
    }

    private String validarUsuario(HttpServletRequest request, boolean exigeContrasena) {
        String nombres = request.getParameter("nombresCompletos");
        String usuario = request.getParameter("nombreUsuario");
        String contrasena = request.getParameter("contrasena");
        String rol = request.getParameter("rol");
        String estado = request.getParameter("estado");

        if (nombres == null || nombres.trim().equals("")) {
            return "Ingresa los nombres completos.";
        }
        if (usuario == null || usuario.trim().equals("")) {
            return "Ingresa el nombre de usuario.";
        }
        if (exigeContrasena && (contrasena == null || contrasena.trim().length() < 6)) {
            return "La contraseña debe tener mínimo 6 caracteres.";
        }
        if (rol == null || rol.trim().equals("")) {
            return "Selecciona un rol.";
        }
        if (estado == null || estado.trim().equals("")) {
            return "Selecciona un estado.";
        }
        try {
            Rol.valueOf(rol.trim().toUpperCase());
        } catch (Exception e) {
            return "Rol no válido.";
        }
        try {
            EstadoUsuario.valueOf(estado.trim().toUpperCase());
        } catch (Exception e) {
            return "Estado no válido.";
        }
        return null;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }
}
