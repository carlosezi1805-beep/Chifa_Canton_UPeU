package Dao;

import Interface.IPedido;
import Model.*;
import Util.ConexionSingleton;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PedidoDaoImpl implements IPedido {

    private final Connection cn;

    public PedidoDaoImpl() {
        cn = ConexionSingleton.getConnection();
    }

    @Override
    public boolean registrar(Pedido p) {

        String sqlPedido = "INSERT INTO PEDIDOS "
                + "(ID_PEDIDO,ID_CLIENTE,ID_USUARIO,ID_MESA,"
                + "TIPO_ATENCION,TOTAL,ESTADO,ESTADO_PAGO,"
                + "OBSERVACION,ID_RESERVA)"
                + " VALUES(?,?,?,?,?,?,?,?,?,?)";

        try {

            cn.setAutoCommit(false);

            if (p.getIdPedido() == 0) {
                p.setIdPedido(obtenerSiguienteValorSecuencia("SEQ_PEDIDOS"));
            }

            if (p.isGenerarBoleta()) {
                p.setEstadoPago(EstadoPago.PAGADO);
                if (p.getMetodoPagoBoleta() == null) {
                    p.setMetodoPagoBoleta(MetodoPago.EFECTIVO);
                }
                if (p.getMontoRecibido() == null || p.getMontoRecibido().compareTo(BigDecimal.ZERO) <= 0) {
                    p.setMontoRecibido(p.getTotal());
                }
            }

            try (PreparedStatement ps = cn.prepareStatement(sqlPedido)) {

                ps.setInt(1, p.getIdPedido());
                setIntONull(ps, 2, p.getIdCliente());
                setIntONull(ps, 3, p.getIdUsuario());
                setIntONull(ps, 4, p.getIdMesa());
                ps.setString(5, p.getTipoAtencion().name());
                ps.setBigDecimal(6, p.getTotal());
                ps.setString(7, p.getEstado().name());
                ps.setString(8, p.getEstadoPago().name());
                ps.setString(9, p.getObservacion());
                setIntONull(ps, 10, p.getIdReserva());

                if (ps.executeUpdate() == 0) {
                    cn.rollback();
                    return false;
                }
            }

            if (p.getDetalles() != null && !p.getDetalles().isEmpty()) {
                for (DetallePedido detalle : p.getDetalles()) {
                    detalle.setIdPedido(p.getIdPedido());

                    if (!registrarDetallePedido(detalle)) {
                        cn.rollback();
                        return false;
                    }
                }
            }

            if (p.isGenerarBoleta()) {
                if (!generarBoletaInterna(p, p.getMetodoPagoBoleta(), p.getMontoRecibido())) {
                    cn.rollback();
                    return false;
                }
            }

            cn.commit();
            return true;

        } catch (SQLException e) {

            try {
                cn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }

            e.printStackTrace();
            return false;

        } finally {

            try {
                cn.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private boolean registrarDetallePedido(DetallePedido d) throws SQLException {

        String sqlDetalle = "INSERT INTO DETALLES_PEDIDO "
                + "(ID_DETALLE,ID_PEDIDO,ID_PRODUCTO,CANTIDAD,PRECIO_UNITARIO,SUBTOTAL) "
                + "VALUES(?,?,?,?,?,?)";

        if (d.getIdDetalle() == 0) {
            d.setIdDetalle(obtenerSiguienteValorSecuencia("SEQ_DETALLES"));
        }

        if (d.getSubtotal() == null && d.getPrecioUnitario() != null) {
            BigDecimal subtotal = d.getPrecioUnitario().multiply(new BigDecimal(d.getCantidad()));
            d.setSubtotal(subtotal);
        }

        try (PreparedStatement ps = cn.prepareStatement(sqlDetalle)) {

            ps.setInt(1, d.getIdDetalle());
            ps.setInt(2, d.getIdPedido());
            ps.setInt(3, d.getIdProducto());
            ps.setInt(4, d.getCantidad());
            ps.setBigDecimal(5, d.getPrecioUnitario());
            ps.setBigDecimal(6, d.getSubtotal());

            return ps.executeUpdate() > 0;
        }
    }

    private int obtenerSiguienteValorSecuencia(String nombreSecuencia) throws SQLException {

        String sql = "SELECT " + nombreSecuencia + ".NEXTVAL AS NUEVO_ID FROM DUAL";

        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("NUEVO_ID");
            }
        }

        throw new SQLException("No se pudo obtener valor de la secuencia " + nombreSecuencia);
    }

    private int obtenerSiguienteNumeroBoleta() throws SQLException {

        String sql = "SELECT NVL(MAX(NUMERO), 1000) + 1 AS NUEVO_NUMERO FROM BOLETAS WHERE SERIE = 'B001'";

        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("NUEVO_NUMERO");
            }
        }

        return 1001;
    }

    private boolean existeBoletaPorPedido(int idPedido) throws SQLException {

        String sql = "SELECT COUNT(*) AS TOTAL FROM BOLETAS WHERE ID_PEDIDO=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idPedido);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt("TOTAL") > 0;
            }
        }
    }

    private boolean generarBoletaInterna(Pedido p, MetodoPago metodoPago, BigDecimal montoRecibido) throws SQLException {

        if (existeBoletaPorPedido(p.getIdPedido())) {
            return true;
        }

        BigDecimal total = p.getTotal() == null ? BigDecimal.ZERO : p.getTotal().setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = total.divide(new BigDecimal("1.18"), 2, RoundingMode.HALF_UP);
        BigDecimal igv = total.subtract(subtotal).setScale(2, RoundingMode.HALF_UP);
        BigDecimal recibido = montoRecibido == null || montoRecibido.compareTo(BigDecimal.ZERO) <= 0
                ? total
                : montoRecibido.setScale(2, RoundingMode.HALF_UP);
        BigDecimal vuelto = recibido.subtract(total);
        if (vuelto.compareTo(BigDecimal.ZERO) < 0) {
            vuelto = BigDecimal.ZERO;
        }

        String sql = "INSERT INTO BOLETAS "
                + "(ID_BOLETA,ID_PEDIDO,TIPO_COMPROBANTE,SERIE,NUMERO,"
                + "CONDICION_PAGO,METODO_PAGO,MONTO_RECIBIDO,VUELTO,"
                + "SUBTOTAL,IGV,TOTAL,MONTO_LETRAS,ESTADO)"
                + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, obtenerSiguienteValorSecuencia("SEQ_BOLETAS"));
            ps.setInt(2, p.getIdPedido());
            ps.setString(3, TipoComprobante.BOLETA.name());
            ps.setString(4, "B001");
            ps.setInt(5, obtenerSiguienteNumeroBoleta());
            ps.setString(6, CondicionPago.CONTADO.name());
            ps.setString(7, (metodoPago == null ? MetodoPago.EFECTIVO : metodoPago).name());
            ps.setBigDecimal(8, recibido);
            ps.setBigDecimal(9, vuelto);
            ps.setBigDecimal(10, subtotal);
            ps.setBigDecimal(11, igv);
            ps.setBigDecimal(12, total);
            ps.setString(13, "TOTAL " + total.toPlainString() + " SOLES");
            ps.setString(14, EstadoBoleta.EMITIDA.name());

            return ps.executeUpdate() > 0;
        }
    }

    private void setIntONull(PreparedStatement ps, int indice, int valor) throws SQLException {
        if (valor == 0) {
            ps.setNull(indice, Types.INTEGER);
        } else {
            ps.setInt(indice, valor);
        }
    }

    @Override
    public boolean actualizar(Pedido p) {

        String sql = "UPDATE PEDIDOS SET "
                + "ID_CLIENTE=?,"
                + "ID_USUARIO=?,"
                + "ID_MESA=?,"
                + "TIPO_ATENCION=?,"
                + "TOTAL=?,"
                + "ESTADO=?,"
                + "ESTADO_PAGO=?,"
                + "OBSERVACION=?,"
                + "ID_RESERVA=? "
                + "WHERE ID_PEDIDO=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            setIntONull(ps, 1, p.getIdCliente());
            setIntONull(ps, 2, p.getIdUsuario());
            setIntONull(ps, 3, p.getIdMesa());
            ps.setString(4, p.getTipoAtencion().name());
            ps.setBigDecimal(5, p.getTotal());
            ps.setString(6, p.getEstado().name());
            ps.setString(7, p.getEstadoPago().name());
            ps.setString(8, p.getObservacion());
            setIntONull(ps, 9, p.getIdReserva());
            ps.setInt(10, p.getIdPedido());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }


    @Override
    public boolean actualizarEstadoPedido(int idPedido, EstadoPedido estado) {

        String sql = "UPDATE PEDIDOS SET ESTADO=? WHERE ID_PEDIDO=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            ps.setInt(2, idPedido);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public boolean actualizarEstadoPago(int idPedido, EstadoPago estadoPago) {

        String sql = "UPDATE PEDIDOS SET ESTADO_PAGO=? WHERE ID_PEDIDO=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, estadoPago.name());
            ps.setInt(2, idPedido);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public boolean eliminar(int idPedido) {

        String sqlDetalle = "DELETE FROM DETALLES_PEDIDO WHERE ID_PEDIDO=?";
        String sqlPedido = "DELETE FROM PEDIDOS WHERE ID_PEDIDO=?";

        try {
            cn.setAutoCommit(false);

            try (PreparedStatement psDetalle = cn.prepareStatement(sqlDetalle)) {
                psDetalle.setInt(1, idPedido);
                psDetalle.executeUpdate();
            }

            try (PreparedStatement psPedido = cn.prepareStatement(sqlPedido)) {
                psPedido.setInt(1, idPedido);
                boolean eliminado = psPedido.executeUpdate() > 0;

                if (eliminado) {
                    cn.commit();
                    return true;
                }

                cn.rollback();
            }

        } catch (SQLException e) {
            try {
                cn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            e.printStackTrace();
        } finally {
            try {
                cn.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        return false;
    }

    @Override
    public boolean confirmarPagoYGenerarBoleta(int idPedido, MetodoPago metodoPago, BigDecimal montoRecibido) {

        String sqlActualizarPago = "UPDATE PEDIDOS SET ESTADO_PAGO=?, OBSERVACION=? WHERE ID_PEDIDO=?";

        try {
            cn.setAutoCommit(false);

            Pedido pedido = buscarPorId(idPedido);

            if (pedido == null) {
                cn.rollback();
                return false;
            }

            pedido.setEstadoPago(EstadoPago.PAGADO);

            if (metodoPago == null) {
                metodoPago = extraerMetodoPagoReferencial(pedido.getObservacion());
            }
            if (metodoPago == null) {
                metodoPago = MetodoPago.EFECTIVO;
            }
            if (montoRecibido == null || montoRecibido.compareTo(BigDecimal.ZERO) <= 0) {
                montoRecibido = pedido.getTotal();
            }

            String observacionLimpia = limpiarMetodoPagoReferencial(pedido.getObservacion());

            try (PreparedStatement ps = cn.prepareStatement(sqlActualizarPago)) {
                ps.setString(1, EstadoPago.PAGADO.name());
                if (observacionLimpia == null || observacionLimpia.trim().equals("")) {
                    ps.setNull(2, Types.VARCHAR);
                } else {
                    ps.setString(2, observacionLimpia);
                }
                ps.setInt(3, idPedido);

                if (ps.executeUpdate() == 0) {
                    cn.rollback();
                    return false;
                }
            }

            pedido.setObservacion(observacionLimpia);

            if (!generarBoletaInterna(pedido, metodoPago, montoRecibido)) {
                cn.rollback();
                return false;
            }

            cn.commit();
            return true;

        } catch (SQLException e) {
            try {
                cn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            e.printStackTrace();
        } finally {
            try {
                cn.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        return false;
    }

    private MetodoPago extraerMetodoPagoReferencial(String observacion) {
        if (observacion == null) {
            return null;
        }

        String obs = observacion.trim();
        String prefijo = "Pago referencial:";

        if (!obs.toLowerCase().startsWith(prefijo.toLowerCase())) {
            return null;
        }

        String resto = obs.substring(prefijo.length()).trim();
        int separador = resto.indexOf("|");
        String metodo = separador >= 0 ? resto.substring(0, separador).trim() : resto.trim();

        try {
            return MetodoPago.valueOf(metodo.toUpperCase());
        } catch (Exception e) {
            return null;
        }
    }

    private String limpiarMetodoPagoReferencial(String observacion) {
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
    public Pedido buscarPorId(int idPedido) {

        String sql = "SELECT * FROM PEDIDOS WHERE ID_PEDIDO=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idPedido);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return convertirPedido(rs);
                }

            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    @Override
    public Pedido buscarPropio(int idPedido, String telefono, String numeroDocumento) {

        String sql = "SELECT p.* "
                + "FROM PEDIDOS p "
                + "INNER JOIN CLIENTES c ON c.ID_CLIENTE = p.ID_CLIENTE "
                + "WHERE p.ID_PEDIDO=? "
                + "AND TRIM(c.TELEFONO)=TRIM(?) "
                + "AND TRIM(c.NUMERO_DOCUMENTO)=TRIM(?)";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idPedido);
            ps.setString(2, telefono == null ? "" : telefono.trim());
            ps.setString(3, numeroDocumento == null ? "" : numeroDocumento.trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return convertirPedido(rs);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    @Override
    public List<Pedido> listar() {

        List<Pedido> lista = new ArrayList<>();

        String sql = "SELECT * FROM PEDIDOS ORDER BY ID_PEDIDO";

        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(convertirPedido(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return lista;
    }

    private Pedido convertirPedido(ResultSet rs) throws SQLException {

        Pedido p = new Pedido();

        p.setIdPedido(rs.getInt("ID_PEDIDO"));
        p.setIdCliente(rs.getInt("ID_CLIENTE"));
        p.setIdUsuario(rs.getInt("ID_USUARIO"));
        p.setIdMesa(rs.getInt("ID_MESA"));
        p.setTipoAtencion(CanalPedido.valueOf(rs.getString("TIPO_ATENCION")));
        p.setTotal(rs.getBigDecimal("TOTAL"));
        p.setEstado(EstadoPedido.valueOf(rs.getString("ESTADO")));
        p.setEstadoPago(EstadoPago.valueOf(rs.getString("ESTADO_PAGO")));
        p.setObservacion(rs.getString("OBSERVACION"));
        p.setFechaPedido(rs.getTimestamp("FECHA_PEDIDO"));
        p.setIdReserva(rs.getInt("ID_RESERVA"));

        return p;
    }
}
