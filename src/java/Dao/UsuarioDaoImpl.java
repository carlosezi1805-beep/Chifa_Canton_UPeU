package Dao;

import Interface.IUsuario;
import Model.EstadoUsuario;
import Model.Rol;
import Model.Usuario;
import Util.ConexionSingleton;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UsuarioDaoImpl implements IUsuario {

    private final Connection cn;

    public UsuarioDaoImpl() {
        cn = ConexionSingleton.getConnection();
    }

    private String passwordParaGuardar(Usuario u) {
        if (u == null || u.getContrasena() == null) {
            return null;
        }

        String password = u.getContrasena().trim();

        // Evita volver a hashear una contraseña que ya venga guardada como SHA-256.
        if (u.esHashSHA256(password)) {
            return password.toLowerCase();
        }

        return u.HashPassword(password);
    }

    private Usuario mapearUsuario(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.setIdUsuario(rs.getInt("ID_USUARIO"));
        u.setNombresCompletos(rs.getString("NOMBRES_COMPLETOS"));
        u.setNombreUsuario(rs.getString("NOMBRE_USUARIO"));
        u.setContrasena(rs.getString("CONTRASENA"));
        u.setRol(Rol.valueOf(rs.getString("ROL")));
        u.setEstado(EstadoUsuario.valueOf(rs.getString("ESTADO")));
        u.setFechaRegistro(rs.getTimestamp("FECHA_REGISTRO"));
        return u;
    }

    @Override
    public boolean registrar(Usuario u) {

        String sql;

        if (u.getIdUsuario() > 0) {
            sql = "INSERT INTO USUARIOS "
                    + "(ID_USUARIO,NOMBRES_COMPLETOS,NOMBRE_USUARIO,"
                    + "CONTRASENA,ROL,ESTADO)"
                    + " VALUES(?,?,?,?,?,?)";
        } else {
            sql = "INSERT INTO USUARIOS "
                    + "(ID_USUARIO,NOMBRES_COMPLETOS,NOMBRE_USUARIO,"
                    + "CONTRASENA,ROL,ESTADO)"
                    + " VALUES(SEQ_USUARIOS.NEXTVAL,?,?,?,?,?)";
        }

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            String passwordHash = passwordParaGuardar(u);

            if (u.getIdUsuario() > 0) {
                ps.setInt(1, u.getIdUsuario());
                ps.setString(2, u.getNombresCompletos());
                ps.setString(3, u.getNombreUsuario());
                ps.setString(4, passwordHash);
                ps.setString(5, u.getRol().name());
                ps.setString(6, u.getEstado().name());
            } else {
                ps.setString(1, u.getNombresCompletos());
                ps.setString(2, u.getNombreUsuario());
                ps.setString(3, passwordHash);
                ps.setString(4, u.getRol().name());
                ps.setString(5, u.getEstado().name());
            }

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public boolean actualizar(Usuario u) {

        String sql = "UPDATE USUARIOS SET "
                + "NOMBRES_COMPLETOS=?,"
                + "NOMBRE_USUARIO=?,"
                + "CONTRASENA=?,"
                + "ROL=?,"
                + "ESTADO=? "
                + "WHERE ID_USUARIO=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            String passwordHash = passwordParaGuardar(u);

            ps.setString(1, u.getNombresCompletos());
            ps.setString(2, u.getNombreUsuario());
            ps.setString(3, passwordHash);
            ps.setString(4, u.getRol().name());
            ps.setString(5, u.getEstado().name());
            ps.setInt(6, u.getIdUsuario());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public boolean eliminar(int idUsuario) {

        String sql = "DELETE FROM USUARIOS WHERE ID_USUARIO=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public Usuario buscarPorId(int idUsuario) {

        String sql = "SELECT * FROM USUARIOS WHERE ID_USUARIO=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearUsuario(rs);
                }

            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    @Override
    public List<Usuario> listar() {

        List<Usuario> lista = new ArrayList<>();

        String sql = "SELECT * FROM USUARIOS ORDER BY ID_USUARIO";

        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearUsuario(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return lista;
    }

    @Override
    public Usuario validarLogin(String nombreUsuario, String contrasena) {

        Usuario helper = new Usuario();
        String passwordHash = helper.HashPassword(contrasena == null ? "" : contrasena.trim());

        String sql = "SELECT * FROM USUARIOS "
                + "WHERE NOMBRE_USUARIO=? "
                + "AND CONTRASENA=? "
                + "AND ESTADO='ACTIVO'";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, nombreUsuario);
            ps.setString(2, passwordHash);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearUsuario(rs);
                }

            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

}
