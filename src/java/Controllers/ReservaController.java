package Controllers;

import Dao.ReservaDaoImpl;
import Interface.IReserva;
import Model.EstadoReserva;
import Model.Reserva;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Date;
import java.util.List;

@WebServlet(name = "ReservaController", urlPatterns = {"/ReservaController"})
public class ReservaController extends HttpServlet {

    private final IReserva rDao = new ReservaDaoImpl();
    private final Gson gson = new Gson();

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

                case "listar": {

                    List<Reserva> lista = rDao.listar();
                    out.print(gson.toJson(lista));
                    return;
                }

                case "buscar": {

                    int idReserva = Integer.parseInt(request.getParameter("idReserva"));

                    Reserva reserva = rDao.buscarPorId(idReserva);

                    if (reserva != null) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.add("data", gson.toJsonTree(reserva));
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Reserva no encontrada");
                    }

                    break;
                }

                case "insertar": {

                    Reserva reserva = new Reserva();

                    reserva.setIdReserva(parseIntOpcional(request.getParameter("idReserva")));
                    reserva.setIdCliente(parseIntOpcional(request.getParameter("idCliente")));
                    reserva.setIdMesa(parseIntOpcional(request.getParameter("idMesa")));
                    reserva.setFechaReserva(Date.valueOf(request.getParameter("fechaReserva")));
                    reserva.setHoraReserva(request.getParameter("horaReserva"));
                    reserva.setCantidadPersonas(Integer.parseInt(request.getParameter("cantidadPersonas")));
                    reserva.setEstado(leerEstadoReserva(request.getParameter("estado")));

                    boolean rpta = rDao.registrar(reserva);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Reserva registrada correctamente");
                        jsonResponse.addProperty("idReserva", reserva.getIdReserva());
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al registrar reserva");
                    }

                    break;
                }

                case "actualizar": {

                    Reserva reserva = new Reserva();

                    reserva.setIdReserva(parseIntOpcional(request.getParameter("idReserva")));
                    reserva.setIdCliente(parseIntOpcional(request.getParameter("idCliente")));
                    reserva.setIdMesa(parseIntOpcional(request.getParameter("idMesa")));
                    reserva.setFechaReserva(Date.valueOf(request.getParameter("fechaReserva")));
                    reserva.setHoraReserva(request.getParameter("horaReserva"));
                    reserva.setCantidadPersonas(Integer.parseInt(request.getParameter("cantidadPersonas")));
                    reserva.setEstado(leerEstadoReserva(request.getParameter("estado")));

                    boolean rpta = rDao.actualizar(reserva);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Reserva actualizada correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al actualizar reserva");
                    }

                    break;
                }

                case "eliminar": {

                    int idReserva = Integer.parseInt(request.getParameter("idReserva"));

                    boolean rpta = rDao.eliminar(idReserva);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Reserva eliminada correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al eliminar reserva");
                    }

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

    private int parseIntOpcional(String valor) {
        if (valor == null || valor.trim().equals("")) {
            return 0;
        }
        return Integer.parseInt(valor.trim());
    }

    private EstadoReserva leerEstadoReserva(String valor) {
        if (valor == null || valor.trim().equals("")) {
            return EstadoReserva.PENDIENTE;
        }
        return EstadoReserva.valueOf(valor.trim().toUpperCase());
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
