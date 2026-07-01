package Controllers;

import Dao.PedidoDaoImpl;
import Interface.IPedido;
import Model.CanalPedido;
import Model.DetallePedido;
import Model.EstadoPago;
import Model.EstadoPedido;
import Model.MetodoPago;
import Model.Pedido;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@WebServlet(name = "PedidoController", urlPatterns = {"/PedidoController"})
public class PedidoController extends HttpServlet {

    private final IPedido pDao = new PedidoDaoImpl();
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

                    List<Pedido> lista = pDao.listar();
                    out.print(gson.toJson(lista));
                    return;
                }

                case "buscar": {

                    int idPedido = Integer.parseInt(request.getParameter("idPedido"));

                    Pedido pedido = pDao.buscarPorId(idPedido);

                    if (pedido != null) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.add("data", gson.toJsonTree(pedido));
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Pedido no encontrado");
                    }

                    break;
                }

                case "buscarPropio": {

                    int idPedido = Integer.parseInt(request.getParameter("idPedido"));
                    String telefono = limpiarTexto(request.getParameter("telefono"));
                    String numeroDocumento = limpiarTexto(request.getParameter("numeroDocumento"));

                    Pedido pedido = pDao.buscarPropio(idPedido, telefono, numeroDocumento);

                    if (pedido != null) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.add("data", gson.toJsonTree(pedido));
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "No se encontró un pedido reciente asociado a tus datos.");
                    }

                    break;
                }

                case "insertar": {

                    Pedido pedido = leerPedido(request);

                    boolean rpta = pDao.registrar(pedido);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", pedido.isGenerarBoleta()
                                ? "Pedido registrado correctamente con su detalle y boleta interna"
                                : "Pedido registrado correctamente con su detalle");
                        jsonResponse.addProperty("idPedido", pedido.getIdPedido());
                        jsonResponse.addProperty("boletaGenerada", pedido.isGenerarBoleta());
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al registrar pedido");
                    }

                    break;
                }

                case "actualizar": {

                    Pedido pedido = leerPedido(request);

                    boolean rpta = pDao.actualizar(pedido);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Pedido actualizado correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al actualizar pedido");
                    }

                    break;
                }


                case "actualizarEstadoPedido":
                case "cambiarEstadoPedido": {

                    int idPedido = Integer.parseInt(request.getParameter("idPedido"));
                    EstadoPedido estado = leerEstadoPedido(request.getParameter("estado"));

                    boolean rpta = pDao.actualizarEstadoPedido(idPedido, estado);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Estado del pedido actualizado correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "No se pudo actualizar el estado del pedido");
                    }

                    break;
                }

                case "actualizarEstadoPago":
                case "cambiarEstadoPago": {

                    int idPedido = Integer.parseInt(request.getParameter("idPedido"));
                    EstadoPago estadoPago = leerEstadoPago(request.getParameter("estadoPago"));

                    boolean rpta = pDao.actualizarEstadoPago(idPedido, estadoPago);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Estado de pago actualizado correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "No se pudo actualizar el estado de pago");
                    }

                    break;
                }

                case "confirmarPago": {

                    int idPedido = Integer.parseInt(request.getParameter("idPedido"));
                    MetodoPago metodoPago = leerMetodoPagoOpcional(request.getParameter("metodoPago"));
                    BigDecimal montoRecibido = leerMontoRecibido(request.getParameter("montoRecibido"));

                    boolean rpta = pDao.confirmarPagoYGenerarBoleta(idPedido, metodoPago, montoRecibido);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Pago confirmado y boleta interna generada correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "No se pudo confirmar el pago ni generar la boleta");
                    }

                    break;
                }

                case "eliminar": {

                    int idPedido = Integer.parseInt(request.getParameter("idPedido"));

                    boolean rpta = pDao.eliminar(idPedido);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Pedido eliminado correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al eliminar pedido");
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

    private String limpiarTexto(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.trim();
    }

    private Pedido leerPedido(HttpServletRequest request) {

        Pedido pedido = new Pedido();

        pedido.setIdPedido(parseIntOpcional(request.getParameter("idPedido")));
        pedido.setIdCliente(parseIntOpcional(request.getParameter("idCliente")));
        pedido.setIdUsuario(parseIntOpcional(request.getParameter("idUsuario")));
        pedido.setIdMesa(parseIntOpcional(request.getParameter("idMesa")));
        pedido.setTipoAtencion(leerTipoAtencion(request.getParameter("tipoAtencion")));
        pedido.setTotal(leerTotal(request));
        pedido.setEstado(leerEstadoPedido(request.getParameter("estado")));
        pedido.setEstadoPago(leerEstadoPago(request.getParameter("estadoPago")));
        pedido.setObservacion(leerObservacionLimpia(request));
        pedido.setDireccionDelivery(leerDireccionDelivery(request));
        pedido.setIdReserva(parseIntOpcional(request.getParameter("idReserva")));
        pedido.setDetalles(leerDetalles(request));

        MetodoPago metodoPago = leerMetodoPago(request.getParameter("metodoPago"));
        pedido.setMetodoPagoBoleta(metodoPago);

        if (pedido.getTipoAtencion() == CanalPedido.RECOJO) {
            // Recojo en tienda: se asume pagado y se genera la boleta interna al registrar.
            pedido.setEstadoPago(EstadoPago.PAGADO);
            pedido.setGenerarBoleta(true);
            pedido.setMontoRecibido(leerMontoRecibido(request.getParameter("montoRecibido")));
        } else if (pedido.getTipoAtencion() == CanalPedido.DELIVERY) {
            // Delivery: queda pendiente, pero se guarda el método referencial para el repartidor.
            // Como la BD actual no tiene columna METODO_PAGO en PEDIDOS, se guarda temporalmente
            // al inicio de OBSERVACION y se limpia cuando el pago se confirma y se genera boleta.
            pedido.setEstadoPago(EstadoPago.PENDIENTE);
            pedido.setGenerarBoleta(false);
            pedido.setObservacion(construirObservacionDelivery(pedido.getObservacion(), metodoPago, pedido.getDireccionDelivery()));
        }

        return pedido;
    }

    private String leerObservacionLimpia(HttpServletRequest request) {
        String observacionCliente = request.getParameter("observacionCliente");
        String observacion = observacionCliente != null ? observacionCliente : request.getParameter("observacion");

        if (observacion == null) {
            return null;
        }

        observacion = observacion.trim();

        if (observacion.equals("") || observacion.equalsIgnoreCase("null")) {
            return null;
        }

        /*
         * Compatibilidad con versiones anteriores del frontend:
         * antes se mezclaban método de pago, dirección y cargo delivery en OBSERVACION.
         * En esta versión se eliminan esas partes técnicas y solo se conserva el comentario real
         * del cliente, por ejemplo: "Sin cebolla" o "Llamar al llegar".
         */
        String[] partes = observacion.split("\\|");
        StringBuilder limpio = new StringBuilder();

        for (String parte : partes) {
            String item = parte == null ? "" : parte.trim();
            String itemLower = item.toLowerCase();

            if (item.equals("")) {
                continue;
            }
            if (itemLower.contains("método de pago")
                    || itemLower.contains("metodo de pago")
                    || itemLower.startsWith("pago referencial:")
                    || itemLower.startsWith("dirección:")
                    || itemLower.startsWith("direccion:")
                    || itemLower.startsWith("cargo delivery")) {
                continue;
            }

            if (limpio.length() > 0) {
                limpio.append(" | ");
            }
            limpio.append(item);
        }

        String resultado = limpio.toString().trim();
        return resultado.equals("") ? null : resultado;
    }

    private String leerDireccionDelivery(HttpServletRequest request) {
        String direccion = request.getParameter("direccionDelivery");
        if (direccion == null || direccion.trim().equals("")) {
            direccion = request.getParameter("direccion");
        }
        if (direccion == null || direccion.trim().equals("")) {
            direccion = request.getParameter("clienteDireccion");
        }
        if (direccion == null) {
            return null;
        }
        direccion = direccion.trim();
        return direccion.equals("") ? null : direccion;
    }

    private String construirObservacionDelivery(String observacionCliente, MetodoPago metodoPago, String direccionDelivery) {
        String metodo = metodoPago == null ? MetodoPago.EFECTIVO.name() : metodoPago.name();
        String observacion = observacionCliente == null ? "" : observacionCliente.trim();
        String direccion = direccionDelivery == null ? "" : direccionDelivery.trim();

        StringBuilder resultado = new StringBuilder("Pago referencial: ").append(metodo);

        if (!direccion.equals("")) {
            resultado.append(" | Dirección: ").append(direccion);
        }

        if (!observacion.equals("")) {
            resultado.append(" | ").append(observacion);
        }

        return resultado.toString();
    }

    private int parseIntOpcional(String valor) {
        if (valor == null || valor.trim().equals("")) {
            return 0;
        }
        return Integer.parseInt(valor.trim());
    }

    private MetodoPago leerMetodoPago(String valor) {
        MetodoPago metodo = leerMetodoPagoOpcional(valor);
        return metodo == null ? MetodoPago.EFECTIVO : metodo;
    }

    private MetodoPago leerMetodoPagoOpcional(String valor) {
        if (valor == null || valor.trim().equals("")) {
            return null;
        }
        return MetodoPago.valueOf(valor.trim().toUpperCase());
    }

    private BigDecimal leerMontoRecibido(String valor) {
        if (valor == null || valor.trim().equals("")) {
            return null;
        }
        return new BigDecimal(valor.trim());
    }

    private BigDecimal leerTotal(HttpServletRequest request) {
        String total = request.getParameter("total");

        if (total != null && !total.trim().equals("")) {
            return new BigDecimal(total.trim());
        }

        List<DetallePedido> detalles = leerDetalles(request);
        BigDecimal suma = BigDecimal.ZERO;

        if (detalles != null) {
            for (DetallePedido detalle : detalles) {
                if (detalle.getSubtotal() == null && detalle.getPrecioUnitario() != null) {
                    detalle.setSubtotal(detalle.getPrecioUnitario().multiply(new BigDecimal(detalle.getCantidad())));
                }
                if (detalle.getSubtotal() != null) {
                    suma = suma.add(detalle.getSubtotal());
                }
            }
        }

        return suma;
    }

    private CanalPedido leerTipoAtencion(String valor) {
        if (valor == null || valor.trim().equals("")) {
            return CanalPedido.DELIVERY;
        }

        String normalizado = valor.trim().toUpperCase();
        normalizado = normalizado.replace("Á", "A").replace("É", "E").replace("Í", "I")
                .replace("Ó", "O").replace("Ú", "U").replace("Ñ", "N");
        normalizado = normalizado.replace("-", "_").replace(" ", "_");

        if (normalizado.equals("LOCAL") || normalizado.equals("EN_LOCAL") || normalizado.equals("MESA")) {
            return CanalPedido.MESA;
        }

        if (normalizado.equals("RECOJO_TIENDA")
                || normalizado.equals("RECOJO_EN_TIENDA")
                || normalizado.equals("RECOGER_EN_TIENDA")
                || normalizado.equals("RECOGER")
                || normalizado.equals("RECOJO")) {
            return CanalPedido.RECOJO;
        }

        if (normalizado.equals("DELIVERY") || normalizado.equals("DELIVERI")) {
            return CanalPedido.DELIVERY;
        }

        return CanalPedido.valueOf(normalizado);
    }

    private EstadoPedido leerEstadoPedido(String valor) {
        if (valor == null || valor.trim().equals("")) {
            return EstadoPedido.PENDIENTE;
        }
        return EstadoPedido.valueOf(valor.trim().toUpperCase());
    }

    private EstadoPago leerEstadoPago(String valor) {
        if (valor == null || valor.trim().equals("")) {
            return EstadoPago.PENDIENTE;
        }
        return EstadoPago.valueOf(valor.trim().toUpperCase());
    }

    private List<DetallePedido> leerDetalles(HttpServletRequest request) {

        String detallesJson = request.getParameter("detalles");

        if (detallesJson == null || detallesJson.trim().equals("")) {
            detallesJson = request.getParameter("carrito");
        }

        if (detallesJson == null || detallesJson.trim().equals("")) {
            return null;
        }

        Type tipoLista = new TypeToken<ArrayList<DetallePedido>>() {
        }.getType();

        return gson.fromJson(detallesJson, tipoLista);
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
