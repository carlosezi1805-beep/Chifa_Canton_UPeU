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
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

@WebServlet(name = "DashboardController", urlPatterns = {"/DashboardController"})
public class DashboardController extends HttpServlet {

    private final Gson gson = new Gson();
    private final Connection cn = ConexionSingleton.getConnection();

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        JsonObject jsonResponse = new JsonObject();

        try (PrintWriter out = response.getWriter()) {

            if (!esAdministrador(request)) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                jsonResponse.addProperty("success", false);
                jsonResponse.addProperty("message", "Acceso denegado. Solo el administrador puede consultar este panel.");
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
                case "resumen":
                    jsonResponse.addProperty("success", true);
                    jsonResponse.add("data", obtenerResumen());
                    break;

                case "pedidos":
                    jsonResponse.addProperty("success", true);
                    jsonResponse.add("data", obtenerPedidosFiltrados(request));
                    break;

                case "ventas":
                    jsonResponse.addProperty("success", true);
                    jsonResponse.add("data", obtenerVentas(request));
                    break;

                case "reportes":
                    jsonResponse.addProperty("success", true);
                    jsonResponse.add("data", obtenerReportes());
                    break;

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

    private JsonObject obtenerResumen() throws SQLException {
        JsonObject data = new JsonObject();

        JsonObject tarjetas = new JsonObject();
        tarjetas.addProperty("ventasDia", consultarDecimal("SELECT NVL(SUM(TOTAL),0) FROM BOLETAS WHERE ESTADO='EMITIDA' AND TRUNC(FECHA_EMISION)=TRUNC(SYSDATE)"));
        tarjetas.addProperty("pedidosHoy", consultarEntero("SELECT COUNT(*) FROM PEDIDOS WHERE TRUNC(FECHA_PEDIDO)=TRUNC(SYSDATE)"));
        tarjetas.addProperty("pendientes", consultarEntero("SELECT COUNT(*) FROM PEDIDOS WHERE ESTADO='PENDIENTE'"));
        tarjetas.addProperty("preparando", consultarEntero("SELECT COUNT(*) FROM PEDIDOS WHERE ESTADO='PREPARANDO'"));
        tarjetas.addProperty("entregados", consultarEntero("SELECT COUNT(*) FROM PEDIDOS WHERE ESTADO='ENTREGADO'"));
        tarjetas.addProperty("cancelados", consultarEntero("SELECT COUNT(*) FROM PEDIDOS WHERE ESTADO='CANCELADO'"));
        data.add("tarjetas", tarjetas);

        data.add("ventasPorDia", consultarLista(
                "SELECT TO_CHAR(TRUNC(FECHA_EMISION),'DD/MM') ETIQUETA, NVL(SUM(TOTAL),0) VALOR "
                + "FROM BOLETAS "
                + "WHERE ESTADO='EMITIDA' AND FECHA_EMISION >= TRUNC(SYSDATE) - 6 "
                + "GROUP BY TRUNC(FECHA_EMISION) ORDER BY TRUNC(FECHA_EMISION)",
                "ETIQUETA", "VALOR"));

        data.add("pedidosPorCanal", consultarLista(
                "SELECT TIPO_ATENCION ETIQUETA, COUNT(*) VALOR FROM PEDIDOS GROUP BY TIPO_ATENCION ORDER BY TIPO_ATENCION",
                "ETIQUETA", "VALOR"));

        data.add("pedidosRecientes", consultarPedidosRecientes(10));
        data.add("reportesRapidos", obtenerReportes());

        return data;
    }

    private JsonArray obtenerPedidosFiltrados(HttpServletRequest request) throws SQLException {
        String sql = "SELECT p.ID_PEDIDO, c.NOMBRES_COMPLETOS CLIENTE, p.TIPO_ATENCION, p.TOTAL, p.ESTADO, "
                + "p.ESTADO_PAGO, p.FECHA_PEDIDO, p.OBSERVACION, b.METODO_PAGO "
                + "FROM PEDIDOS p "
                + "LEFT JOIN CLIENTES c ON c.ID_CLIENTE = p.ID_CLIENTE "
                + "LEFT JOIN BOLETAS b ON b.ID_PEDIDO = p.ID_PEDIDO "
                + "WHERE 1=1 ";

        String fechaInicio = request.getParameter("fechaInicio");
        String fechaFin = request.getParameter("fechaFin");
        String tipoAtencion = limpiarFiltro(request.getParameter("tipoAtencion"));
        String metodoPago = limpiarFiltro(request.getParameter("metodoPago"));
        String estadoPedido = limpiarFiltro(request.getParameter("estadoPedido"));

        if (fechaInicio != null && !fechaInicio.trim().equals("")) {
            sql += " AND TRUNC(p.FECHA_PEDIDO) >= ?";
        }
        if (fechaFin != null && !fechaFin.trim().equals("")) {
            sql += " AND TRUNC(p.FECHA_PEDIDO) <= ?";
        }
        if (tipoAtencion != null) {
            sql += " AND p.TIPO_ATENCION = ?";
        }
        if (metodoPago != null) {
            sql += " AND b.METODO_PAGO = ?";
        }
        if (estadoPedido != null) {
            sql += " AND p.ESTADO = ?";
        }
        sql += " ORDER BY p.FECHA_PEDIDO DESC";

        JsonArray lista = new JsonArray();
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            int i = 1;
            if (fechaInicio != null && !fechaInicio.trim().equals("")) {
                ps.setDate(i++, Date.valueOf(fechaInicio.trim()));
            }
            if (fechaFin != null && !fechaFin.trim().equals("")) {
                ps.setDate(i++, Date.valueOf(fechaFin.trim()));
            }
            if (tipoAtencion != null) {
                ps.setString(i++, tipoAtencion);
            }
            if (metodoPago != null) {
                ps.setString(i++, metodoPago);
            }
            if (estadoPedido != null) {
                ps.setString(i++, estadoPedido);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JsonObject item = new JsonObject();
                    item.addProperty("idPedido", rs.getInt("ID_PEDIDO"));
                    item.addProperty("cliente", rs.getString("CLIENTE"));
                    item.addProperty("tipoAtencion", rs.getString("TIPO_ATENCION"));
                    item.addProperty("total", rs.getBigDecimal("TOTAL"));
                    item.addProperty("estado", rs.getString("ESTADO"));
                    item.addProperty("estadoPago", rs.getString("ESTADO_PAGO"));
                    item.addProperty("fechaPedido", rs.getTimestamp("FECHA_PEDIDO") == null ? null : rs.getTimestamp("FECHA_PEDIDO").toString());
                    item.addProperty("observacion", rs.getString("OBSERVACION"));
                    item.addProperty("metodoPago", rs.getString("METODO_PAGO"));
                    lista.add(item);
                }
            }
        }
        return lista;
    }

    private JsonObject obtenerVentas(HttpServletRequest request) throws SQLException {
        JsonObject data = new JsonObject();
        JsonArray ventas = new JsonArray();

        String sql = "SELECT b.ID_BOLETA, b.ID_PEDIDO, c.NOMBRES_COMPLETOS CLIENTE, b.METODO_PAGO, "
                + "b.TOTAL, b.ESTADO, b.FECHA_EMISION, b.SERIE, b.NUMERO "
                + "FROM BOLETAS b "
                + "INNER JOIN PEDIDOS p ON p.ID_PEDIDO = b.ID_PEDIDO "
                + "LEFT JOIN CLIENTES c ON c.ID_CLIENTE = p.ID_CLIENTE "
                + "ORDER BY b.FECHA_EMISION DESC";

        BigDecimal totalEmitido = BigDecimal.ZERO;
        int emitidas = 0;
        int anuladas = 0;

        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                JsonObject item = new JsonObject();
                BigDecimal total = rs.getBigDecimal("TOTAL");
                String estado = rs.getString("ESTADO");

                item.addProperty("idBoleta", rs.getInt("ID_BOLETA"));
                item.addProperty("idPedido", rs.getInt("ID_PEDIDO"));
                item.addProperty("cliente", rs.getString("CLIENTE"));
                item.addProperty("metodoPago", rs.getString("METODO_PAGO"));
                item.addProperty("total", total);
                item.addProperty("estado", estado);
                item.addProperty("fechaEmision", rs.getTimestamp("FECHA_EMISION") == null ? null : rs.getTimestamp("FECHA_EMISION").toString());
                item.addProperty("comprobante", rs.getString("SERIE") + "-" + rs.getInt("NUMERO"));
                ventas.add(item);

                if ("EMITIDA".equalsIgnoreCase(estado)) {
                    emitidas++;
                    if (total != null) {
                        totalEmitido = totalEmitido.add(total);
                    }
                } else if ("ANULADA".equalsIgnoreCase(estado)) {
                    anuladas++;
                }
            }
        }

        JsonObject resumen = new JsonObject();
        resumen.addProperty("totalEmitido", totalEmitido);
        resumen.addProperty("emitidas", emitidas);
        resumen.addProperty("anuladas", anuladas);

        data.add("resumen", resumen);
        data.add("ventas", ventas);
        data.add("metodosPago", consultarLista(
                "SELECT METODO_PAGO ETIQUETA, COUNT(*) VALOR FROM BOLETAS GROUP BY METODO_PAGO ORDER BY METODO_PAGO",
                "ETIQUETA", "VALOR"));

        return data;
    }

    private JsonObject obtenerReportes() throws SQLException {
        JsonObject data = new JsonObject();
        data.add("productosMasVendidos", consultarLista(
                "SELECT * FROM ("
                + "SELECT pr.NOMBRE ETIQUETA, SUM(d.CANTIDAD) VALOR "
                + "FROM DETALLES_PEDIDO d INNER JOIN PRODUCTOS pr ON pr.ID_PRODUCTO = d.ID_PRODUCTO "
                + "GROUP BY pr.NOMBRE ORDER BY SUM(d.CANTIDAD) DESC"
                + ") WHERE ROWNUM <= 5",
                "ETIQUETA", "VALOR"));
        data.add("metodosPago", consultarLista(
                "SELECT METODO_PAGO ETIQUETA, COUNT(*) VALOR FROM BOLETAS GROUP BY METODO_PAGO ORDER BY METODO_PAGO",
                "ETIQUETA", "VALOR"));
        data.add("pedidosCancelados", consultarLista(
                "SELECT TO_CHAR(TRUNC(FECHA_PEDIDO),'DD/MM') ETIQUETA, COUNT(*) VALOR "
                + "FROM PEDIDOS WHERE ESTADO='CANCELADO' GROUP BY TRUNC(FECHA_PEDIDO) ORDER BY TRUNC(FECHA_PEDIDO)",
                "ETIQUETA", "VALOR"));
        data.add("pedidosPorEstado", consultarLista(
                "SELECT ESTADO ETIQUETA, COUNT(*) VALOR FROM PEDIDOS GROUP BY ESTADO ORDER BY ESTADO",
                "ETIQUETA", "VALOR"));
        return data;
    }

    private JsonArray consultarPedidosRecientes(int limite) throws SQLException {
        JsonArray lista = new JsonArray();
        String sql = "SELECT * FROM ("
                + "SELECT p.ID_PEDIDO, c.NOMBRES_COMPLETOS CLIENTE, p.TIPO_ATENCION, p.TOTAL, p.ESTADO, "
                + "p.ESTADO_PAGO, p.FECHA_PEDIDO, b.METODO_PAGO "
                + "FROM PEDIDOS p "
                + "LEFT JOIN CLIENTES c ON c.ID_CLIENTE = p.ID_CLIENTE "
                + "LEFT JOIN BOLETAS b ON b.ID_PEDIDO = p.ID_PEDIDO "
                + "ORDER BY p.FECHA_PEDIDO DESC"
                + ") WHERE ROWNUM <= ?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JsonObject item = new JsonObject();
                    item.addProperty("idPedido", rs.getInt("ID_PEDIDO"));
                    item.addProperty("cliente", rs.getString("CLIENTE"));
                    item.addProperty("tipoAtencion", rs.getString("TIPO_ATENCION"));
                    item.addProperty("total", rs.getBigDecimal("TOTAL"));
                    item.addProperty("estado", rs.getString("ESTADO"));
                    item.addProperty("estadoPago", rs.getString("ESTADO_PAGO"));
                    item.addProperty("fechaPedido", rs.getTimestamp("FECHA_PEDIDO") == null ? null : rs.getTimestamp("FECHA_PEDIDO").toString());
                    item.addProperty("metodoPago", rs.getString("METODO_PAGO"));
                    lista.add(item);
                }
            }
        }
        return lista;
    }

    private JsonArray consultarLista(String sql, String columnaEtiqueta, String columnaValor) throws SQLException {
        JsonArray lista = new JsonArray();
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                JsonObject item = new JsonObject();
                item.addProperty("etiqueta", rs.getString(columnaEtiqueta));
                item.addProperty("valor", rs.getBigDecimal(columnaValor));
                lista.add(item);
            }
        }
        return lista;
    }

    private BigDecimal consultarDecimal(String sql) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                BigDecimal valor = rs.getBigDecimal(1);
                return valor == null ? BigDecimal.ZERO : valor;
            }
        }
        return BigDecimal.ZERO;
    }

    private int consultarEntero(String sql) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 0;
    }

    private String limpiarFiltro(String valor) {
        if (valor == null || valor.trim().equals("") || valor.equalsIgnoreCase("TODOS")) {
            return null;
        }
        return valor.trim().toUpperCase();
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
