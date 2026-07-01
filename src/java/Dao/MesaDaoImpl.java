package Dao;

import Interface.IMesa;
import Model.Mesa;
import Model.EstadoMesa;
import Util.ConexionSingleton;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MesaDaoImpl implements IMesa {

    private final Connection cn;

    public MesaDaoImpl() {
        cn = ConexionSingleton.getConnection();
    }

    @Override
    public boolean registrar(Mesa mesa) {
        String sql = "INSERT INTO MESAS (ID_MESA, CODIGO_MESA, CAPACIDAD, ESTADO) VALUES (?,?,?,?)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, mesa.getIdMesa());
            ps.setString(2, mesa.getCodigoMesa());
            ps.setInt(3, mesa.getCapacidad());
            ps.setString(4, mesa.getEstado().name());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean actualizar(Mesa mesa) {
        String sql = "UPDATE MESAS SET CODIGO_MESA=?, CAPACIDAD=?, ESTADO=? WHERE ID_MESA=?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, mesa.getCodigoMesa());
            ps.setInt(2, mesa.getCapacidad());
            ps.setString(3, mesa.getEstado().name());
            ps.setInt(4, mesa.getIdMesa());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean eliminar(int idMesa) {
        String sql = "DELETE FROM MESAS WHERE ID_MESA=?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idMesa);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public Mesa buscarPorId(int idMesa) {
        String sql = "SELECT * FROM MESAS WHERE ID_MESA=?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idMesa);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Mesa mesa = new Mesa();
                    mesa.setIdMesa(rs.getInt("ID_MESA"));
                    mesa.setCodigoMesa(rs.getString("CODIGO_MESA"));
                    mesa.setCapacidad(rs.getInt("CAPACIDAD"));
                    mesa.setEstado(EstadoMesa.valueOf(rs.getString("ESTADO")));
                    mesa.setFechaRegistro(rs.getTimestamp("FECHA_REGISTRO"));
                    return mesa;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public List<Mesa> listar() {
        List<Mesa> lista = new ArrayList<>();
        String sql = "SELECT * FROM MESAS ORDER BY ID_MESA";
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Mesa mesa = new Mesa();
                mesa.setIdMesa(rs.getInt("ID_MESA"));
                mesa.setCodigoMesa(rs.getString("CODIGO_MESA"));
                mesa.setCapacidad(rs.getInt("CAPACIDAD"));
                mesa.setEstado(EstadoMesa.valueOf(rs.getString("ESTADO")));
                mesa.setFechaRegistro(rs.getTimestamp("FECHA_REGISTRO"));
                lista.add(mesa);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }
}
