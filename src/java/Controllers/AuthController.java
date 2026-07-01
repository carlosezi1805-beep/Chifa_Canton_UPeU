package Controllers;

import Dao.ClienteDaoImpl;
import Dao.UsuarioDaoImpl;
import Interface.ICliente;
import Interface.IUsuario;
import Model.Cliente;
import Model.Usuario;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@WebServlet(name = "AuthController", urlPatterns = {"/AuthController"})
public class AuthController extends HttpServlet {

    private final IUsuario uDao = new UsuarioDaoImpl();
    private final ICliente cDao = new ClienteDaoImpl();
    private final Gson gson = new Gson();

    // Seguridad básica contra fuerza bruta en el login interno.
    // Es temporal en memoria: si se reinicia GlassFish, se reinicia el conteo.
    private static final int MAX_INTENTOS_FALLIDOS = 5;
    // Duración progresiva del bloqueo: 1.er bloqueo 2 min, 2.do 7 min, 3.er 10 min, luego 20 min.
    // Es una protección simple en memoria para el proyecto académico.
    private static final int[] MINUTOS_BLOQUEO = {2, 7, 10, 20};
    private static final Map<String, Integer> intentosFallidos = new ConcurrentHashMap<>();
    private static final Map<String, Long> bloqueadosHasta = new ConcurrentHashMap<>();
    private static final Map<String, Integer> cantidadBloqueos = new ConcurrentHashMap<>();

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String action = request.getParameter("action");
        JsonObject jsonResponse = new JsonObject();

        try (PrintWriter out = response.getWriter()) {

            if (action == null) {
                jsonResponse.addProperty("success", false);
                jsonResponse.addProperty("message", "No se envió ninguna acción");
                out.print(gson.toJson(jsonResponse));
                return;
            }

            switch (action) {

                case "login": {

                    String usuario = limpiarTexto(request.getParameter("usuario"));
                    String password = request.getParameter("password");
                    String claveIntentos = obtenerClaveIntentos(usuario, request);

                    if (estaBloqueado(claveIntentos)) {
                        agregarDatosBloqueo(jsonResponse, claveIntentos);
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Acceso bloqueado temporalmente. Espera a que termine el contador.");
                        break;
                    }

                    Usuario us = uDao.validarLogin(usuario, password);

                    if (us != null) {

                        limpiarIntentos(claveIntentos);

                        HttpSession sesion = request.getSession(true);

                        sesion.setAttribute("usuarioSesion", us);
                        // También se guarda como "usuario" para mantener el mismo estilo del filtro usado en clase.
                        sesion.setAttribute("usuario", us);
                        sesion.setAttribute("idUsuario", us.getIdUsuario());
                        sesion.setAttribute("nombreUsuario", us.getNombreUsuario());
                        sesion.setAttribute("nombresCompletos", us.getNombresCompletos());
                        sesion.setAttribute("rol", us.getRol().name());

                        // No enviamos la contraseña hasheada al frontend.
                        us.setContrasena(null);

                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Inicio de sesión exitoso");
                        jsonResponse.addProperty("redirectUrl", obtenerRutaPorRol(us.getRol().name()));
                        jsonResponse.add("userData", gson.toJsonTree(us));

                    } else {

                        registrarIntentoFallido(claveIntentos);

                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("failedAttempts", intentosFallidos.getOrDefault(claveIntentos, 0));
                        jsonResponse.addProperty("maxAttempts", MAX_INTENTOS_FALLIDOS);

                        if (estaBloqueado(claveIntentos)) {
                            agregarDatosBloqueo(jsonResponse, claveIntentos);
                            jsonResponse.addProperty("message", "Acceso bloqueado temporalmente. Espera a que termine el contador.");
                        } else {
                            int intentosRestantes = Math.max(0, MAX_INTENTOS_FALLIDOS - intentosFallidos.getOrDefault(claveIntentos, 0));
                            jsonResponse.addProperty("remainingAttempts", intentosRestantes);
                            jsonResponse.addProperty("message", "Usuario o contraseña incorrectos");
                        }
                    }

                    break;
                }


                case "session": {

                    HttpSession sesion = request.getSession(false);

                    if (sesion != null && sesion.getAttribute("idUsuario") != null) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("idUsuario", sesion.getAttribute("idUsuario").toString());
                        jsonResponse.addProperty("nombreUsuario", String.valueOf(sesion.getAttribute("nombreUsuario")));
                        jsonResponse.addProperty("nombresCompletos", String.valueOf(sesion.getAttribute("nombresCompletos")));
                        jsonResponse.addProperty("rol", String.valueOf(sesion.getAttribute("rol")));
                        jsonResponse.addProperty("redirectUrl", obtenerRutaPorRol(String.valueOf(sesion.getAttribute("rol"))));
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "No hay sesión activa");
                    }

                    break;
                }

                case "registrarCliente": {

                    Cliente c = new Cliente();

                    c.setTipoDocumento(request.getParameter("tipoDocumento"));
                    c.setNumeroDocumento(request.getParameter("numeroDocumento"));
                    c.setNombresCompletos(request.getParameter("nombresCompletos"));
                    c.setEmail(request.getParameter("email"));
                    c.setTelefono(request.getParameter("telefono"));
                    c.setDireccion(request.getParameter("direccion"));

                    boolean rpta = cDao.registrar(c);

                    if (rpta) {

                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Cliente registrado correctamente");

                    } else {

                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al registrar cliente");
                    }

                    break;
                }

                case "logout": {

                    HttpSession sesion = request.getSession(false);

                    if (sesion != null) {
                        sesion.invalidate();
                    }

                    jsonResponse.addProperty("success", true);
                    jsonResponse.addProperty("message", "Sesión cerrada correctamente");

                    break;
                }

                default: {

                    jsonResponse.addProperty("success", false);
                    jsonResponse.addProperty("message", "Acción no reconocida");
                    break;
                }
            }

            out.print(gson.toJson(jsonResponse));

        } catch (Exception e) {

            jsonResponse.addProperty("success", false);
            jsonResponse.addProperty("message", e.getMessage());

            response.getWriter().print(gson.toJson(jsonResponse));
        }
    }

    private String limpiarTexto(String texto) {
        return texto == null ? "" : texto.trim();
    }

    private String obtenerClaveIntentos(String usuario, HttpServletRequest request) {
        String usuarioNormalizado = usuario == null ? "" : usuario.trim().toLowerCase();

        // Si el usuario dejó vacío el campo, se controla por IP para evitar intentos repetidos sin usuario.
        if (usuarioNormalizado.isEmpty()) {
            return "ip:" + request.getRemoteAddr();
        }

        return "usuario:" + usuarioNormalizado;
    }

    private boolean estaBloqueado(String clave) {
        Long tiempoFin = bloqueadosHasta.get(clave);

        if (tiempoFin == null) {
            return false;
        }

        if (System.currentTimeMillis() >= tiempoFin) {
            // Se acabó el bloqueo actual. Se limpian intentos, pero se mantiene
            // la cantidad de bloqueos para que el siguiente bloqueo dure más.
            intentosFallidos.remove(clave);
            bloqueadosHasta.remove(clave);
            return false;
        }

        return true;
    }

    private long segundosRestantesBloqueo(String clave) {
        Long tiempoFin = bloqueadosHasta.get(clave);

        if (tiempoFin == null) {
            return 0;
        }

        long restante = tiempoFin - System.currentTimeMillis();
        return Math.max(1, (restante + 999) / 1000);
    }

    private int minutosDelBloqueoActual(String clave) {
        int bloqueos = Math.max(1, cantidadBloqueos.getOrDefault(clave, 1));
        int posicion = Math.min(bloqueos - 1, MINUTOS_BLOQUEO.length - 1);
        return MINUTOS_BLOQUEO[posicion];
    }

    private void agregarDatosBloqueo(JsonObject jsonResponse, String clave) {
        jsonResponse.addProperty("locked", true);
        jsonResponse.addProperty("remainingSeconds", segundosRestantesBloqueo(clave));
        jsonResponse.addProperty("lockMinutes", minutosDelBloqueoActual(clave));
        jsonResponse.addProperty("lockLevel", cantidadBloqueos.getOrDefault(clave, 1));
        jsonResponse.addProperty("failedAttempts", intentosFallidos.getOrDefault(clave, MAX_INTENTOS_FALLIDOS));
        jsonResponse.addProperty("maxAttempts", MAX_INTENTOS_FALLIDOS);
    }

    private void registrarIntentoFallido(String clave) {
        int intentos = intentosFallidos.getOrDefault(clave, 0) + 1;
        intentosFallidos.put(clave, intentos);

        if (intentos >= MAX_INTENTOS_FALLIDOS) {
            int bloqueos = cantidadBloqueos.getOrDefault(clave, 0) + 1;
            cantidadBloqueos.put(clave, bloqueos);

            int posicion = Math.min(bloqueos - 1, MINUTOS_BLOQUEO.length - 1);
            long duracionMs = MINUTOS_BLOQUEO[posicion] * 60L * 1000L;
            bloqueadosHasta.put(clave, System.currentTimeMillis() + duracionMs);
        }
    }

    private void limpiarIntentos(String clave) {
        intentosFallidos.remove(clave);
        bloqueadosHasta.remove(clave);
        cantidadBloqueos.remove(clave);
    }

    private String obtenerRutaPorRol(String rol) {
        if (rol == null) {
            return "interno/login.html";
        }

        switch (rol.toUpperCase()) {
            case "ADMINISTRADOR":
                return "interno/admin.html";
            case "CAJERO":
                return "interno/caja.html";
            case "MESERO":
                return "interno/mesero.html";
            case "COCINA":
                return "interno/cocina.html";
            case "REPARTIDOR":
                return "interno/repartidor.html";
            case "SISTEMAS":
                return "interno/sistemas.html";
            default:
                return "interno/login.html";
        }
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