package Controllers;

import Util.ConexionSingleton;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

@WebServlet(name = "PanelInternoController", urlPatterns = {"/PanelInternoController"})
public class PanelInternoController extends HttpServlet {

    private final Gson gson = new Gson();
    private final Connection cn = ConexionSingleton.getConnection();

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        JsonObject jsonResponse = new JsonObject();

        try (PrintWriter out = response.getWriter()) {
            HttpSession sesion = request.getSession(false);
            if (sesion == null || sesion.getAttribute("idUsuario") == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                jsonResponse.addProperty("success", false);
                jsonResponse.addProperty("message", "No hay sesión activa.");
                out.print(gson.toJson(jsonResponse));
                return;
            }

            String action = request.getParameter("action");
            if (action == null || action.trim().equals("")) {
                jsonResponse.addProperty("success", false);
                jsonResponse.addProperty("message", "No se envió ninguna acción.");
                out.print(gson.toJson(jsonResponse));
                return;
            }

            switch (action) {
                case "cajero":
                    if (!rolPermitido(sesion, "CAJERO", "ADMINISTRADOR")) {
                        denegar(response, out, jsonResponse);
                        return;
                    }
                    jsonResponse.addProperty("success", true);
                    jsonResponse.add("data", obtenerPanelCajero());
                    break;

                case "cocina":
                    if (!rolPermitido(sesion, "COCINA", "ADMINISTRADOR")) {
                        denegar(response, out, jsonResponse);
                        return;
                    }
                    jsonResponse.addProperty("success", true);
                    jsonResponse.add("data", obtenerPanelCocina());
                    break;

                case "mesero":
                    if (!rolPermitido(sesion, "MESERO", "ADMINISTRADOR")) {
                        denegar(response, out, jsonResponse);
                        return;
                    }
                    jsonResponse.addProperty("success", true);
                    jsonResponse.add("data", obtenerPanelMesero());
                    break;

                case "repartidor":
                    if (!rolPermitido(sesion, "REPARTIDOR", "ADMINISTRADOR")) {
                        denegar(response, out, jsonResponse);
                        return;
                    }
                    jsonResponse.addProperty("success", true);
                    jsonResponse.add("data", obtenerPanelRepartidor());
                    break;

                case "sistemas":
                    if (!rolPermitido(sesion, "SISTEMAS", "ADMINISTRADOR")) {
                        denegar(response, out, jsonResponse);
                        return;
                    }
                    jsonResponse.addProperty("success", true);
                    jsonResponse.add("data", obtenerPanelSistemas());
                    break;

                case "detallesPedido":
                    jsonResponse.addProperty("success", true);
                    jsonResponse.add("data", obtenerDetallesPedido(parseInt(request.getParameter("idPedido"))));
                    break;

                case "actualizarMesa":
                    if (!rolPermitido(sesion, "MESERO", "ADMINISTRADOR")) {
                        denegar(response, out, jsonResponse);
                        return;
                    }
                    boolean mesaOk = actualizarMesa(parseInt(request.getParameter("idMesa")), textoMayus(request.getParameter("estado")));
                    jsonResponse.addProperty("success", mesaOk);
                    jsonResponse.addProperty("message", mesaOk ? "Mesa actualizada correctamente." : "No se pudo actualizar la mesa.");
                    break;

                default:
                    jsonResponse.addProperty("success", false);
                    jsonResponse.addProperty("message", "Acción no reconocida.");
                    break;
            }

            out.print(gson.toJson(jsonResponse));

        } catch (Exception e) {
            jsonResponse.addProperty("success", false);
            jsonResponse.addProperty("message", e.getMessage());
            response.getWriter().print(gson.toJson(jsonResponse));
        }
    }

    private boolean rolPermitido(HttpSession sesion, String... rolesPermitidos) {
        Object rolObj = sesion.getAttribute("rol");
        if (rolObj == null) {
            return false;
        }
        String rol = rolObj.toString().toUpperCase();
        for (String permitido : rolesPermitidos) {
            if (rol.equalsIgnoreCase(permitido)) {
                return true;
            }
        }
        return false;
    }

    private void denegar(HttpServletResponse response, PrintWriter out, JsonObject jsonResponse) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        jsonResponse.addProperty("success", false);
        jsonResponse.addProperty("message", "No tienes permiso para consultar este panel.");
        out.print(gson.toJson(jsonResponse));
    }

    private JsonObject obtenerPanelCajero() throws SQLException {
        JsonObject data = new JsonObject();
        JsonObject tarjetas = new JsonObject();
        tarjetas.addProperty("pendientes", entero("SELECT COUNT(*) FROM PEDIDOS WHERE ESTADO_PAGO='PENDIENTE'"));
        tarjetas.addProperty("pagados", entero("SELECT COUNT(*) FROM PEDIDOS WHERE ESTADO_PAGO='PAGADO'"));
        tarjetas.addProperty("regularizar", entero("SELECT COUNT(*) FROM PEDIDOS WHERE ESTADO_PAGO='POR_REGULARIZAR'"));
        tarjetas.addProperty("anulados", entero("SELECT COUNT(*) FROM PEDIDOS WHERE ESTADO_PAGO='ANULADO'"));
        data.add("tarjetas", tarjetas);
        data.add("pedidos", pedidosResumen("WHERE 1=1 ORDER BY p.FECHA_PEDIDO DESC", 40, true));
        data.add("ventas", ventasRecientes());
        return data;
    }

    private JsonObject obtenerPanelCocina() throws SQLException {
        JsonObject data = new JsonObject();
        JsonObject tarjetas = new JsonObject();
        tarjetas.addProperty("pendientes", entero("SELECT COUNT(*) FROM PEDIDOS WHERE ESTADO='PENDIENTE'"));
        tarjetas.addProperty("preparando", entero("SELECT COUNT(*) FROM PEDIDOS WHERE ESTADO='PREPARANDO'"));
        tarjetas.addProperty("listos", entero("SELECT COUNT(*) FROM PEDIDOS WHERE ESTADO='LISTO'"));
        tarjetas.addProperty("prioridad", proximoPedidoPendiente());
        data.add("tarjetas", tarjetas);
        data.add("pedidos", pedidosResumen("WHERE p.ESTADO IN ('PENDIENTE','PREPARANDO') ORDER BY p.FECHA_PEDIDO ASC", 30, true));
        return data;
    }

    private JsonObject obtenerPanelMesero() throws SQLException {
        JsonObject data = new JsonObject();
        JsonObject tarjetas = new JsonObject();
        tarjetas.addProperty("mesasOcupadas", entero("SELECT COUNT(*) FROM MESAS WHERE ESTADO='OCUPADA'"));
        tarjetas.addProperty("totalMesas", entero("SELECT COUNT(*) FROM MESAS"));
        tarjetas.addProperty("pedidosMesa", entero("SELECT COUNT(*) FROM PEDIDOS WHERE TIPO_ATENCION='MESA' AND TRUNC(FECHA_PEDIDO)=TRUNC(SYSDATE)"));
        tarjetas.addProperty("enCocina", entero("SELECT COUNT(*) FROM PEDIDOS WHERE TIPO_ATENCION='MESA' AND ESTADO IN ('PENDIENTE','PREPARANDO','LISTO')"));
        tarjetas.addProperty("servidos", entero("SELECT COUNT(*) FROM PEDIDOS WHERE TIPO_ATENCION='MESA' AND ESTADO='ENTREGADO'"));
        data.add("tarjetas", tarjetas);
        data.add("mesas", mesas());
        data.add("productos", productosActivos());
        data.add("pedidos", pedidosResumen("WHERE p.TIPO_ATENCION='MESA' ORDER BY p.FECHA_PEDIDO DESC", 30, true));
        return data;
    }

    private JsonObject obtenerPanelRepartidor() throws SQLException {
        JsonObject data = new JsonObject();
        JsonObject tarjetas = new JsonObject();
        tarjetas.addProperty("pendientes", entero("SELECT COUNT(*) FROM PEDIDOS WHERE TIPO_ATENCION='DELIVERY' AND ESTADO='LISTO'"));
        tarjetas.addProperty("enCamino", entero("SELECT COUNT(*) FROM PEDIDOS WHERE TIPO_ATENCION='DELIVERY' AND ESTADO IN ('EN_REPARTO','EN_CAMINO')"));
        tarjetas.addProperty("entregados", entero("SELECT COUNT(*) FROM PEDIDOS WHERE TIPO_ATENCION='DELIVERY' AND ESTADO='ENTREGADO'"));
        data.add("tarjetas", tarjetas);
        data.add("pedidos", pedidosResumen("WHERE p.TIPO_ATENCION='DELIVERY' AND p.ESTADO IN ('LISTO','EN_REPARTO','EN_CAMINO') ORDER BY p.FECHA_PEDIDO ASC", 20, true));
        return data;
    }

    private JsonObject obtenerPanelSistemas() throws SQLException {
        JsonObject data = new JsonObject();
        JsonObject tarjetas = new JsonObject();
        tarjetas.addProperty("conexion", probarConexion() ? "Estable" : "Inestable");
        tarjetas.addProperty("pedidos", entero("SELECT COUNT(*) FROM PEDIDOS"));
        tarjetas.addProperty("pedidosCocina", entero("SELECT COUNT(*) FROM PEDIDOS WHERE ESTADO IN ('PENDIENTE','PREPARANDO','LISTO')"));
        tarjetas.addProperty("usuariosActivos", entero("SELECT COUNT(*) FROM USUARIOS WHERE ESTADO='ACTIVO'"));
        tarjetas.addProperty("productosActivos", entero("SELECT COUNT(*) FROM PRODUCTOS WHERE ESTADO='ACTIVO'"));
        tarjetas.addProperty("reservasPendientes", entero("SELECT COUNT(*) FROM RESERVAS WHERE ESTADO='PENDIENTE'"));
        tarjetas.addProperty("boletasEmitidas", entero("SELECT COUNT(*) FROM BOLETAS WHERE ESTADO='EMITIDA'"));
        tarjetas.addProperty("cancelados", entero("SELECT COUNT(*) FROM PEDIDOS WHERE ESTADO='CANCELADO'"));
        data.add("tarjetas", tarjetas);
        data.add("pedidosProblema", pedidosResumen("WHERE p.ESTADO='CANCELADO' OR p.ESTADO_PAGO IN ('POR_REGULARIZAR','ANULADO') ORDER BY p.FECHA_PEDIDO DESC", 20, false));
        data.add("impresionCocina", pedidosResumen("WHERE p.ESTADO IN ('PENDIENTE','PREPARANDO','LISTO') ORDER BY p.FECHA_PEDIDO DESC", 12, false));
        data.add("usuarios", usuarios());
        return data;
    }

    private JsonArray pedidosResumen(String condicion, int limite, boolean incluirDetalle) throws SQLException {
        JsonArray lista = new JsonArray();
        String sql = "SELECT * FROM ("
                + "SELECT p.ID_PEDIDO, p.ID_CLIENTE, c.NOMBRES_COMPLETOS CLIENTE, c.TELEFONO, c.DIRECCION, "
                + "p.ID_USUARIO, u.NOMBRES_COMPLETOS USUARIO, p.ID_MESA, m.CODIGO_MESA, p.TIPO_ATENCION, "
                + "p.TOTAL, p.ESTADO, p.ESTADO_PAGO, p.OBSERVACION, p.FECHA_PEDIDO, b.METODO_PAGO METODO_PAGO_BOLETA "
                + "FROM PEDIDOS p "
                + "LEFT JOIN CLIENTES c ON c.ID_CLIENTE=p.ID_CLIENTE "
                + "LEFT JOIN USUARIOS u ON u.ID_USUARIO=p.ID_USUARIO "
                + "LEFT JOIN MESAS m ON m.ID_MESA=p.ID_MESA "
                + "LEFT JOIN BOLETAS b ON b.ID_PEDIDO=p.ID_PEDIDO "
                + condicion
                + ") WHERE ROWNUM <= ?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JsonObject item = pedidoJson(rs);
                    if (incluirDetalle) {
                        item.add("detalles", obtenerDetallesPedido(rs.getInt("ID_PEDIDO")));
                    }
                    lista.add(item);
                }
            }
        }
        return lista;
    }

    private JsonObject pedidoJson(ResultSet rs) throws SQLException {
        JsonObject item = new JsonObject();
        String observacion = rs.getString("OBSERVACION");
        String metodoBoleta = rs.getString("METODO_PAGO_BOLETA");
        String metodoReferencial = extraerMetodoPagoReferencial(observacion);
        String observacionLimpia = limpiarObservacionParaVista(observacion);

        item.addProperty("idPedido", rs.getInt("ID_PEDIDO"));
        item.addProperty("idCliente", rs.getInt("ID_CLIENTE"));
        item.addProperty("cliente", rs.getString("CLIENTE"));
        item.addProperty("telefono", rs.getString("TELEFONO"));
        item.addProperty("direccion", rs.getString("DIRECCION"));
        item.addProperty("idUsuario", rs.getInt("ID_USUARIO"));
        item.addProperty("usuario", rs.getString("USUARIO"));
        item.addProperty("idMesa", rs.getInt("ID_MESA"));
        item.addProperty("mesa", rs.getString("CODIGO_MESA"));
        item.addProperty("tipoAtencion", rs.getString("TIPO_ATENCION"));
        item.addProperty("total", rs.getBigDecimal("TOTAL"));
        item.addProperty("estado", rs.getString("ESTADO"));
        item.addProperty("estadoPago", rs.getString("ESTADO_PAGO"));
        item.addProperty("observacion", observacionLimpia);
        item.addProperty("observacionOriginal", observacion);
        item.addProperty("fechaPedido", rs.getTimestamp("FECHA_PEDIDO") == null ? null : rs.getTimestamp("FECHA_PEDIDO").toString());
        item.addProperty("hora", rs.getTimestamp("FECHA_PEDIDO") == null ? "" : rs.getTimestamp("FECHA_PEDIDO").toLocalDateTime().toLocalTime().withNano(0).toString());
        item.addProperty("metodoPago", metodoBoleta != null ? metodoBoleta : metodoReferencial);
        return item;
    }

    private JsonArray obtenerDetallesPedido(int idPedido) throws SQLException {
        JsonArray detalles = new JsonArray();
        String sql = "SELECT d.ID_DETALLE, d.ID_PEDIDO, d.ID_PRODUCTO, pr.NOMBRE, pr.IMAGEN, d.CANTIDAD, "
                + "d.PRECIO_UNITARIO, d.SUBTOTAL "
                + "FROM DETALLES_PEDIDO d INNER JOIN PRODUCTOS pr ON pr.ID_PRODUCTO=d.ID_PRODUCTO "
                + "WHERE d.ID_PEDIDO=? ORDER BY d.ID_DETALLE";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idPedido);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JsonObject item = new JsonObject();
                    item.addProperty("idDetalle", rs.getInt("ID_DETALLE"));
                    item.addProperty("idPedido", rs.getInt("ID_PEDIDO"));
                    item.addProperty("idProducto", rs.getInt("ID_PRODUCTO"));
                    item.addProperty("producto", rs.getString("NOMBRE"));
                    item.addProperty("imagen", rs.getString("IMAGEN"));
                    item.addProperty("cantidad", rs.getInt("CANTIDAD"));
                    item.addProperty("precioUnitario", rs.getBigDecimal("PRECIO_UNITARIO"));
                    item.addProperty("subtotal", rs.getBigDecimal("SUBTOTAL"));
                    detalles.add(item);
                }
            }
        }
        return detalles;
    }

    private JsonArray ventasRecientes() throws SQLException {
        JsonArray lista = new JsonArray();
        String sql = "SELECT * FROM ("
                + "SELECT b.ID_BOLETA, b.ID_PEDIDO, c.NOMBRES_COMPLETOS CLIENTE, b.METODO_PAGO, b.TOTAL, b.ESTADO, "
                + "b.FECHA_EMISION, b.SERIE, b.NUMERO "
                + "FROM BOLETAS b INNER JOIN PEDIDOS p ON p.ID_PEDIDO=b.ID_PEDIDO "
                + "LEFT JOIN CLIENTES c ON c.ID_CLIENTE=p.ID_CLIENTE ORDER BY b.FECHA_EMISION DESC"
                + ") WHERE ROWNUM <= 20";
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                JsonObject item = new JsonObject();
                item.addProperty("idBoleta", rs.getInt("ID_BOLETA"));
                item.addProperty("idPedido", rs.getInt("ID_PEDIDO"));
                item.addProperty("cliente", rs.getString("CLIENTE"));
                item.addProperty("metodoPago", rs.getString("METODO_PAGO"));
                item.addProperty("total", rs.getBigDecimal("TOTAL"));
                item.addProperty("estado", rs.getString("ESTADO"));
                item.addProperty("fechaEmision", rs.getTimestamp("FECHA_EMISION") == null ? null : rs.getTimestamp("FECHA_EMISION").toString());
                item.addProperty("serie", rs.getString("SERIE"));
                item.addProperty("numero", rs.getInt("NUMERO"));
                lista.add(item);
            }
        }
        return lista;
    }

    private JsonArray mesas() throws SQLException {
        JsonArray lista = new JsonArray();
        String sql = "SELECT ID_MESA, CODIGO_MESA, CAPACIDAD, ESTADO FROM MESAS ORDER BY ID_MESA";
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                JsonObject item = new JsonObject();
                item.addProperty("idMesa", rs.getInt("ID_MESA"));
                item.addProperty("codigoMesa", rs.getString("CODIGO_MESA"));
                item.addProperty("capacidad", rs.getInt("CAPACIDAD"));
                item.addProperty("estado", rs.getString("ESTADO"));
                lista.add(item);
            }
        }
        return lista;
    }

    private JsonArray productosActivos() throws SQLException {
        JsonArray lista = new JsonArray();
        String sql = "SELECT ID_PRODUCTO, CODIGO_PRODUCTO, CATEGORIA, NOMBRE, PRECIO, IMAGEN, ESTADO FROM PRODUCTOS WHERE ESTADO='ACTIVO' ORDER BY CATEGORIA, NOMBRE";
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                JsonObject item = new JsonObject();
                item.addProperty("idProducto", rs.getInt("ID_PRODUCTO"));
                item.addProperty("codigoProducto", rs.getString("CODIGO_PRODUCTO"));
                item.addProperty("categoria", rs.getString("CATEGORIA"));
                item.addProperty("nombre", rs.getString("NOMBRE"));
                item.addProperty("precio", rs.getBigDecimal("PRECIO"));
                item.addProperty("imagen", rs.getString("IMAGEN"));
                item.addProperty("estado", rs.getString("ESTADO"));
                lista.add(item);
            }
        }
        return lista;
    }

    private JsonArray usuarios() throws SQLException {
        JsonArray lista = new JsonArray();
        String sql = "SELECT ID_USUARIO, NOMBRES_COMPLETOS, NOMBRE_USUARIO, ROL, ESTADO FROM USUARIOS ORDER BY ROL, NOMBRES_COMPLETOS";
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                JsonObject item = new JsonObject();
                item.addProperty("idUsuario", rs.getInt("ID_USUARIO"));
                item.addProperty("nombresCompletos", rs.getString("NOMBRES_COMPLETOS"));
                item.addProperty("nombreUsuario", rs.getString("NOMBRE_USUARIO"));
                item.addProperty("rol", rs.getString("ROL"));
                item.addProperty("estado", rs.getString("ESTADO"));
                lista.add(item);
            }
        }
        return lista;
    }

    private boolean actualizarMesa(int idMesa, String estado) throws SQLException {
        if (!estado.equals("DISPONIBLE") && !estado.equals("OCUPADA") && !estado.equals("RESERVADA") && !estado.equals("INACTIVA")) {
            return false;
        }
        String sql = "UPDATE MESAS SET ESTADO=? WHERE ID_MESA=?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, estado);
            ps.setInt(2, idMesa);
            return ps.executeUpdate() > 0;
        }
    }

    private int proximoPedidoPendiente() throws SQLException {
        String sql = "SELECT ID_PEDIDO FROM (SELECT ID_PEDIDO FROM PEDIDOS WHERE ESTADO='PENDIENTE' ORDER BY FECHA_PEDIDO ASC) WHERE ROWNUM=1";
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt("ID_PEDIDO");
            }
        }
        return 0;
    }

    private int entero(String sql) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 0;
    }

    private boolean probarConexion() {
        try (PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM DUAL"); ResultSet rs = ps.executeQuery()) {
            return rs.next();
        } catch (Exception e) {
            return false;
        }
    }

    private int parseInt(String valor) {
        if (valor == null || valor.trim().equals("")) {
            return 0;
        }
        return Integer.parseInt(valor.trim());
    }

    private String textoMayus(String valor) {
        return valor == null ? "" : valor.trim().toUpperCase();
    }

    private String extraerMetodoPagoReferencial(String observacion) {
        if (observacion == null) {
            return null;
        }
        String prefijo = "Pago referencial:";
        String obs = observacion.trim();
        if (!obs.toLowerCase().startsWith(prefijo.toLowerCase())) {
            if (obs.toUpperCase().contains("EFECTIVO")) return "EFECTIVO";
            if (obs.toUpperCase().contains("TARJETA")) return "TARJETA";
            if (obs.toUpperCase().contains("YAPE")) return "YAPE";
            if (obs.toUpperCase().contains("PLIN")) return "PLIN";
            return null;
        }
        String resto = obs.substring(prefijo.length()).trim();
        int separador = resto.indexOf("|");
        String metodo = separador >= 0 ? resto.substring(0, separador).trim() : resto.trim();
        return metodo.equals("") ? null : metodo.toUpperCase();
    }

    private String limpiarObservacionParaVista(String observacion) {
        if (observacion == null) {
            return null;
        }
        String obs = observacion.trim();
        String prefijo = "Pago referencial:";
        if (!obs.toLowerCase().startsWith(prefijo.toLowerCase())) {
            return obs.equals("") ? null : obs;
        }
        int separador = obs.indexOf("|");
        if (separador < 0) {
            return null;
        }
        String limpio = obs.substring(separador + 1).trim();
        return limpio.equals("") ? null : limpio;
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
