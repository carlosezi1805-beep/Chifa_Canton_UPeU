package Dao;

import Interface.IBoleta;
import Model.Boleta;
import Model.CondicionPago;
import Model.EstadoBoleta;
import Model.MetodoPago;
import Model.TipoComprobante;
import Util.ConexionSingleton;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BoletaDaoImpl implements IBoleta {

    private final Connection cn;

    public BoletaDaoImpl() {
        cn = ConexionSingleton.getConnection();
    }

    @Override
    public boolean registrar(Boleta b) {

        String sql = "INSERT INTO BOLETAS "
                + "(ID_BOLETA,ID_PEDIDO,TIPO_COMPROBANTE,SERIE,NUMERO,"
                + "CONDICION_PAGO,METODO_PAGO,MONTO_RECIBIDO,VUELTO,"
                + "SUBTOTAL,IGV,TOTAL,MONTO_LETRAS,ESTADO)"
                + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, b.getIdBoleta());
            ps.setInt(2, b.getIdPedido());
            ps.setString(3, b.getTipoComprobante().name());
            ps.setString(4, b.getSerie());
            ps.setInt(5, b.getNumero());
            ps.setString(6, b.getCondicionPago().name());
            ps.setString(7, b.getMetodoPago().name());
            ps.setBigDecimal(8, b.getMontoRecibido());
            ps.setBigDecimal(9, b.getVuelto());
            ps.setBigDecimal(10, b.getSubtotal());
            ps.setBigDecimal(11, b.getIgv());
            ps.setBigDecimal(12, b.getTotal());
            ps.setString(13, b.getMontoLetras());
            ps.setString(14, b.getEstado().name());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public boolean actualizar(Boleta b) {

        String sql = "UPDATE BOLETAS SET "
                + "ID_PEDIDO=?,"
                + "TIPO_COMPROBANTE=?,"
                + "SERIE=?,"
                + "NUMERO=?,"
                + "CONDICION_PAGO=?,"
                + "METODO_PAGO=?,"
                + "MONTO_RECIBIDO=?,"
                + "VUELTO=?,"
                + "SUBTOTAL=?,"
                + "IGV=?,"
                + "TOTAL=?,"
                + "MONTO_LETRAS=?,"
                + "ESTADO=? "
                + "WHERE ID_BOLETA=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, b.getIdPedido());
            ps.setString(2, b.getTipoComprobante().name());
            ps.setString(3, b.getSerie());
            ps.setInt(4, b.getNumero());
            ps.setString(5, b.getCondicionPago().name());
            ps.setString(6, b.getMetodoPago().name());
            ps.setBigDecimal(7, b.getMontoRecibido());
            ps.setBigDecimal(8, b.getVuelto());
            ps.setBigDecimal(9, b.getSubtotal());
            ps.setBigDecimal(10, b.getIgv());
            ps.setBigDecimal(11, b.getTotal());
            ps.setString(12, b.getMontoLetras());
            ps.setString(13, b.getEstado().name());
            ps.setInt(14, b.getIdBoleta());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public boolean eliminar(int idBoleta) {

        String sql = "DELETE FROM BOLETAS WHERE ID_BOLETA=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idBoleta);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public Boleta buscarPorId(int idBoleta) {

        String sql = "SELECT * FROM BOLETAS WHERE ID_BOLETA=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idBoleta);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    Boleta b = new Boleta();

                    b.setIdBoleta(rs.getInt("ID_BOLETA"));
                    b.setIdPedido(rs.getInt("ID_PEDIDO"));
                    b.setTipoComprobante(TipoComprobante.valueOf(rs.getString("TIPO_COMPROBANTE")));
                    b.setSerie(rs.getString("SERIE"));
                    b.setNumero(rs.getInt("NUMERO"));
                    b.setFechaEmision(rs.getTimestamp("FECHA_EMISION"));
                    b.setCondicionPago(CondicionPago.valueOf(rs.getString("CONDICION_PAGO")));
                    b.setMetodoPago(MetodoPago.valueOf(rs.getString("METODO_PAGO")));
                    b.setMontoRecibido(rs.getBigDecimal("MONTO_RECIBIDO"));
                    b.setVuelto(rs.getBigDecimal("VUELTO"));
                    b.setSubtotal(rs.getBigDecimal("SUBTOTAL"));
                    b.setIgv(rs.getBigDecimal("IGV"));
                    b.setTotal(rs.getBigDecimal("TOTAL"));
                    b.setMontoLetras(rs.getString("MONTO_LETRAS"));
                    b.setEstado(EstadoBoleta.valueOf(rs.getString("ESTADO")));

                    return b;
                }

            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    @Override
    public List<Boleta> listar() {

        List<Boleta> lista = new ArrayList<>();

        String sql = "SELECT * FROM BOLETAS ORDER BY ID_BOLETA";

        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Boleta b = new Boleta();

                b.setIdBoleta(rs.getInt("ID_BOLETA"));
                b.setIdPedido(rs.getInt("ID_PEDIDO"));
                b.setTipoComprobante(TipoComprobante.valueOf(rs.getString("TIPO_COMPROBANTE")));
                b.setSerie(rs.getString("SERIE"));
                b.setNumero(rs.getInt("NUMERO"));
                b.setFechaEmision(rs.getTimestamp("FECHA_EMISION"));
                b.setCondicionPago(CondicionPago.valueOf(rs.getString("CONDICION_PAGO")));
                b.setMetodoPago(MetodoPago.valueOf(rs.getString("METODO_PAGO")));
                b.setMontoRecibido(rs.getBigDecimal("MONTO_RECIBIDO"));
                b.setVuelto(rs.getBigDecimal("VUELTO"));
                b.setSubtotal(rs.getBigDecimal("SUBTOTAL"));
                b.setIgv(rs.getBigDecimal("IGV"));
                b.setTotal(rs.getBigDecimal("TOTAL"));
                b.setMontoLetras(rs.getString("MONTO_LETRAS"));
                b.setEstado(EstadoBoleta.valueOf(rs.getString("ESTADO")));

                lista.add(b);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return lista;
    }

}