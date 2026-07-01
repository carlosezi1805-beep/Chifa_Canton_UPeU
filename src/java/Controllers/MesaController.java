package Controllers;

import Dao.MesaDaoImpl;
import Interface.IMesa;
import Model.Mesa;
import Model.EstadoMesa;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet(name = "MesaController", urlPatterns = {"/MesaController"})
public class MesaController extends HttpServlet {

    private final IMesa mDao = new MesaDaoImpl();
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

                    List<Mesa> lista = mDao.listar();
                    out.print(gson.toJson(lista));
                    return;
                }

                case "buscar": {

                    int idMesa = Integer.parseInt(request.getParameter("idMesa"));

                    Mesa mesa = mDao.buscarPorId(idMesa);

                    if (mesa != null) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.add("data", gson.toJsonTree(mesa));
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Mesa no encontrada");
                    }

                    break;
                }

                case "insertar": {

                    Mesa mesa = new Mesa();

                    mesa.setIdMesa(Integer.parseInt(request.getParameter("idMesa")));
                    mesa.setCodigoMesa(request.getParameter("codigoMesa"));
                    mesa.setCapacidad(Integer.parseInt(request.getParameter("capacidad")));
                    mesa.setEstado(EstadoMesa.valueOf(request.getParameter("estado")));

                    boolean rpta = mDao.registrar(mesa);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Mesa registrada correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al registrar mesa");
                    }

                    break;
                }

                case "actualizar": {

                    Mesa mesa = new Mesa();

                    mesa.setIdMesa(Integer.parseInt(request.getParameter("idMesa")));
                    mesa.setCodigoMesa(request.getParameter("codigoMesa"));
                    mesa.setCapacidad(Integer.parseInt(request.getParameter("capacidad")));
                    mesa.setEstado(EstadoMesa.valueOf(request.getParameter("estado")));

                    boolean rpta = mDao.actualizar(mesa);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Mesa actualizada correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al actualizar mesa");
                    }

                    break;
                }

                case "eliminar": {

                    int idMesa = Integer.parseInt(request.getParameter("idMesa"));

                    boolean rpta = mDao.eliminar(idMesa);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Mesa eliminada correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al eliminar mesa");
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