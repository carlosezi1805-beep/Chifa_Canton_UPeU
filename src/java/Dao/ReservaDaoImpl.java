package Dao;

import Interface.IReserva;
import Model.EstadoReserva;
import Model.Reserva;
import Util.ConexionSingleton;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReservaDaoImpl implements IReserva {

    private final Connection cn;

    public ReservaDaoImpl() {
        cn = ConexionSingleton.getConnection();
    }

    @Override
    public boolean registrar(Reserva r) {

        String sql = "INSERT INTO RESERVAS "
                + "(ID_RESERVA,ID_CLIENTE,ID_MESA,FECHA_RESERVA,"
                + "HORA_RESERVA,CANTIDAD_PERSONAS,ESTADO)"
                + " VALUES(?,?,?,?,?,?,?)";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            if (r.getIdReserva() == 0) {
                r.setIdReserva(obtenerSiguienteIdReserva());
            }

            ps.setInt(1, r.getIdReserva());
            setIntONull(ps, 2, r.getIdCliente());
            setIntONull(ps, 3, r.getIdMesa());
            ps.setDate(4, r.getFechaReserva());
            ps.setString(5, r.getHoraReserva());
            ps.setInt(6, r.getCantidadPersonas());
            ps.setString(7, r.getEstado().name());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    private int obtenerSiguienteIdReserva() throws SQLException {

        String sql = "SELECT SEQ_RESERVAS.NEXTVAL AS NUEVO_ID FROM DUAL";

        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("NUEVO_ID");
            }
        }

        throw new SQLException("No se pudo obtener valor de SEQ_RESERVAS");
    }

    private void setIntONull(PreparedStatement ps, int indice, int valor) throws SQLException {
        if (valor == 0) {
            ps.setNull(indice, Types.INTEGER);
        } else {
            ps.setInt(indice, valor);
        }
    }

    @Override
    public boolean actualizar(Reserva r) {

        String sql = "UPDATE RESERVAS SET "
                + "ID_CLIENTE=?,"
                + "ID_MESA=?,"
                + "FECHA_RESERVA=?,"
                + "HORA_RESERVA=?,"
                + "CANTIDAD_PERSONAS=?,"
                + "ESTADO=? "
                + "WHERE ID_RESERVA=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            setIntONull(ps, 1, r.getIdCliente());
            setIntONull(ps, 2, r.getIdMesa());
            ps.setDate(3, r.getFechaReserva());
            ps.setString(4, r.getHoraReserva());
            ps.setInt(5, r.getCantidadPersonas());
            ps.setString(6, r.getEstado().name());
            ps.setInt(7, r.getIdReserva());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public boolean eliminar(int idReserva) {

        String sql = "DELETE FROM RESERVAS WHERE ID_RESERVA=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idReserva);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public Reserva buscarPorId(int idReserva) {

        String sql = "SELECT * FROM RESERVAS WHERE ID_RESERVA=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idReserva);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    Reserva r = new Reserva();

                    r.setIdReserva(rs.getInt("ID_RESERVA"));
                    r.setIdCliente(rs.getInt("ID_CLIENTE"));
                    r.setIdMesa(rs.getInt("ID_MESA"));
                    r.setFechaReserva(rs.getDate("FECHA_RESERVA"));
                    r.setHoraReserva(rs.getString("HORA_RESERVA"));
                    r.setCantidadPersonas(rs.getInt("CANTIDAD_PERSONAS"));
                    r.setEstado(EstadoReserva.valueOf(rs.getString("ESTADO")));
                    r.setFechaCreacion(rs.getTimestamp("FECHA_CREACION"));

                    return r;
                }

            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    @Override
    public List<Reserva> listar() {

        List<Reserva> lista = new ArrayList<>();

        String sql = "SELECT * FROM RESERVAS ORDER BY ID_RESERVA";

        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Reserva r = new Reserva();

                r.setIdReserva(rs.getInt("ID_RESERVA"));
                r.setIdCliente(rs.getInt("ID_CLIENTE"));
                r.setIdMesa(rs.getInt("ID_MESA"));
                r.setFechaReserva(rs.getDate("FECHA_RESERVA"));
                r.setHoraReserva(rs.getString("HORA_RESERVA"));
                r.setCantidadPersonas(rs.getInt("CANTIDAD_PERSONAS"));
                r.setEstado(EstadoReserva.valueOf(rs.getString("ESTADO")));
                r.setFechaCreacion(rs.getTimestamp("FECHA_CREACION"));

                lista.add(r);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return lista;
    }

}