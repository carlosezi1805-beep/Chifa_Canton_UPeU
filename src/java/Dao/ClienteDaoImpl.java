package Dao;

import Interface.ICliente;
import Model.Cliente;
import Util.ConexionSingleton;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClienteDaoImpl implements ICliente {

    private final Connection cn;

    public ClienteDaoImpl() {
        cn = ConexionSingleton.getConnection();
    }

    @Override
    public boolean registrar(Cliente cliente) {

        String sql = "INSERT INTO CLIENTES "
                + "(ID_CLIENTE,TIPO_DOCUMENTO,NUMERO_DOCUMENTO,"
                + "NOMBRES_COMPLETOS,EMAIL,TELEFONO,DIRECCION)"
                + " VALUES (?,?,?,?,?,?,?)";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            if (cliente.getIdCliente() == 0) {
                cliente.setIdCliente(obtenerSiguienteIdCliente());
            }

            ps.setInt(1, cliente.getIdCliente());
            ps.setString(2, cliente.getTipoDocumento());
            ps.setString(3, cliente.getNumeroDocumento());
            ps.setString(4, cliente.getNombresCompletos());
            ps.setString(5, cliente.getEmail());
            ps.setString(6, cliente.getTelefono());
            ps.setString(7, cliente.getDireccion());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    private int obtenerSiguienteIdCliente() throws SQLException {

        String sql = "SELECT SEQ_CLIENTES.NEXTVAL AS NUEVO_ID FROM DUAL";

        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("NUEVO_ID");
            }
        }

        throw new SQLException("No se pudo obtener valor de SEQ_CLIENTES");
    }

    @Override
    public boolean actualizar(Cliente cliente) {

        String sql = "UPDATE CLIENTES SET "
                + "TIPO_DOCUMENTO=?,"
                + "NUMERO_DOCUMENTO=?,"
                + "NOMBRES_COMPLETOS=?,"
                + "EMAIL=?,"
                + "TELEFONO=?,"
                + "DIRECCION=? "
                + "WHERE ID_CLIENTE=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, cliente.getTipoDocumento());
            ps.setString(2, cliente.getNumeroDocumento());
            ps.setString(3, cliente.getNombresCompletos());
            ps.setString(4, cliente.getEmail());
            ps.setString(5, cliente.getTelefono());
            ps.setString(6, cliente.getDireccion());
            ps.setInt(7, cliente.getIdCliente());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public boolean eliminar(int idCliente) {

        String sql = "DELETE FROM CLIENTES WHERE ID_CLIENTE=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idCliente);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public Cliente buscarPorId(int idCliente) {

        String sql = "SELECT * FROM CLIENTES WHERE ID_CLIENTE=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idCliente);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {

                Cliente c = new Cliente();

                c.setIdCliente(rs.getInt("ID_CLIENTE"));
                c.setTipoDocumento(rs.getString("TIPO_DOCUMENTO"));
                c.setNumeroDocumento(rs.getString("NUMERO_DOCUMENTO"));
                c.setNombresCompletos(rs.getString("NOMBRES_COMPLETOS"));
                c.setEmail(rs.getString("EMAIL"));
                c.setTelefono(rs.getString("TELEFONO"));
                c.setDireccion(rs.getString("DIRECCION"));
                c.setFechaRegistro(rs.getTimestamp("FECHA_REGISTRO"));

                return c;
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    @Override
    public List<Cliente> listar() {

        List<Cliente> lista = new ArrayList<>();

        String sql = "SELECT * FROM CLIENTES ORDER BY ID_CLIENTE";

        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Cliente c = new Cliente();

                c.setIdCliente(rs.getInt("ID_CLIENTE"));
                c.setTipoDocumento(rs.getString("TIPO_DOCUMENTO"));
                c.setNumeroDocumento(rs.getString("NUMERO_DOCUMENTO"));
                c.setNombresCompletos(rs.getString("NOMBRES_COMPLETOS"));
                c.setEmail(rs.getString("EMAIL"));
                c.setTelefono(rs.getString("TELEFONO"));
                c.setDireccion(rs.getString("DIRECCION"));
                c.setFechaRegistro(rs.getTimestamp("FECHA_REGISTRO"));

                lista.add(c);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return lista;
    }
}