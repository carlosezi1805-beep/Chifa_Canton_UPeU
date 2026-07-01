package Controllers;

import Dao.BoletaDaoImpl;
import Interface.IBoleta;
import Model.Boleta;
import Model.CondicionPago;
import Model.EstadoBoleta;
import Model.MetodoPago;
import Model.TipoComprobante;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.util.List;

@WebServlet(name = "BoletaController", urlPatterns = {"/BoletaController"})
public class BoletaController extends HttpServlet {

    private final IBoleta bDao = new BoletaDaoImpl();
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

                    List<Boleta> lista = bDao.listar();
                    out.print(gson.toJson(lista));
                    return;
                }

                case "buscar": {

                    int idBoleta = Integer.parseInt(request.getParameter("idBoleta"));

                    Boleta boleta = bDao.buscarPorId(idBoleta);

                    if (boleta != null) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.add("data", gson.toJsonTree(boleta));
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Boleta no encontrada");
                    }

                    break;
                }

                case "insertar": {

                    Boleta boleta = new Boleta();

                    boleta.setIdBoleta(Integer.parseInt(request.getParameter("idBoleta")));
                    boleta.setIdPedido(Integer.parseInt(request.getParameter("idPedido")));
                    boleta.setTipoComprobante(
                            TipoComprobante.valueOf(
                                    request.getParameter("tipoComprobante").toUpperCase()
                            )
                    );
                    boleta.setSerie(request.getParameter("serie"));
                    boleta.setNumero(Integer.parseInt(request.getParameter("numero")));
                    boleta.setCondicionPago(
                            CondicionPago.valueOf(
                                    request.getParameter("condicionPago").toUpperCase()
                            )
                    );
                    boleta.setMetodoPago(
                            MetodoPago.valueOf(
                                    request.getParameter("metodoPago").toUpperCase()
                            )
                    );
                    boleta.setMontoRecibido(new BigDecimal(request.getParameter("montoRecibido")));
                    boleta.setVuelto(new BigDecimal(request.getParameter("vuelto")));
                    boleta.setSubtotal(new BigDecimal(request.getParameter("subtotal")));
                    boleta.setIgv(new BigDecimal(request.getParameter("igv")));
                    boleta.setTotal(new BigDecimal(request.getParameter("total")));
                    boleta.setMontoLetras(request.getParameter("montoLetras"));
                    boleta.setEstado(
                            EstadoBoleta.valueOf(
                                    request.getParameter("estado").toUpperCase()
                            )
                    );

                    boolean rpta = bDao.registrar(boleta);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Boleta registrada correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al registrar boleta");
                    }

                    break;
                }

                case "actualizar": {

                    Boleta boleta = new Boleta();

                    boleta.setIdBoleta(Integer.parseInt(request.getParameter("idBoleta")));
                    boleta.setIdPedido(Integer.parseInt(request.getParameter("idPedido")));
                    boleta.setTipoComprobante(
                            TipoComprobante.valueOf(
                                    request.getParameter("tipoComprobante").toUpperCase()
                            )
                    );
                    boleta.setSerie(request.getParameter("serie"));
                    boleta.setNumero(Integer.parseInt(request.getParameter("numero")));
                    boleta.setCondicionPago(
                            CondicionPago.valueOf(
                                    request.getParameter("condicionPago").toUpperCase()
                            )
                    );
                    boleta.setMetodoPago(
                            MetodoPago.valueOf(
                                    request.getParameter("metodoPago").toUpperCase()
                            )
                    );
                    boleta.setMontoRecibido(new BigDecimal(request.getParameter("montoRecibido")));
                    boleta.setVuelto(new BigDecimal(request.getParameter("vuelto")));
                    boleta.setSubtotal(new BigDecimal(request.getParameter("subtotal")));
                    boleta.setIgv(new BigDecimal(request.getParameter("igv")));
                    boleta.setTotal(new BigDecimal(request.getParameter("total")));
                    boleta.setMontoLetras(request.getParameter("montoLetras"));
                    boleta.setEstado(
                            EstadoBoleta.valueOf(
                                    request.getParameter("estado").toUpperCase()
                            )
                    );

                    boolean rpta = bDao.actualizar(boleta);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Boleta actualizada correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al actualizar boleta");
                    }

                    break;
                }

                case "eliminar": {

                    int idBoleta = Integer.parseInt(request.getParameter("idBoleta"));

                    boolean rpta = bDao.eliminar(idBoleta);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Boleta eliminada correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al eliminar boleta");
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