package Dao;

import Interface.IProducto;
import Model.EstadoProducto;
import Model.Producto;
import Util.ConexionSingleton;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProductoDaoImpl implements IProducto {

    private final Connection cn;

    public ProductoDaoImpl() {
        cn = ConexionSingleton.getConnection();
    }

    @Override
    public boolean registrar(Producto p) {

        String sql = "INSERT INTO PRODUCTOS "
                + "(ID_PRODUCTO,CODIGO_PRODUCTO,CATEGORIA,NOMBRE,"
                + "UNIDAD_MEDIDA,PRECIO,IMAGEN,DESCRIPCION,ESTADO)"
                + " VALUES(?,?,?,?,?,?,?,?,?)";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, p.getIdProducto());
            ps.setString(2, p.getCodigoProducto());
            ps.setString(3, p.getCategoria());
            ps.setString(4, p.getNombre());
            ps.setString(5, p.getUnidadMedida());
            ps.setBigDecimal(6, p.getPrecio());
            ps.setString(7, p.getImagen());
            ps.setString(8, p.getDescripcion());
            ps.setString(9, p.getEstado().name());

            return ps.executeUpdate() > 0;

        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        return false;
    }

    @Override
    public boolean actualizar(Producto p) {

        String sql = "UPDATE PRODUCTOS SET "
                + "CODIGO_PRODUCTO=?,"
                + "CATEGORIA=?,"
                + "NOMBRE=?,"
                + "UNIDAD_MEDIDA=?,"
                + "PRECIO=?,"
                + "IMAGEN=?,"
                + "DESCRIPCION=?,"
                + "ESTADO=? "
                + "WHERE ID_PRODUCTO=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, p.getCodigoProducto());
            ps.setString(2, p.getCategoria());
            ps.setString(3, p.getNombre());
            ps.setString(4, p.getUnidadMedida());
            ps.setBigDecimal(5, p.getPrecio());
            ps.setString(6, p.getImagen());
            ps.setString(7, p.getDescripcion());
            ps.setString(8, p.getEstado().name());
            ps.setInt(9, p.getIdProducto());

            return ps.executeUpdate() > 0;

        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        return false;
    }

    @Override
    public boolean eliminar(int idProducto) {

        String sql = "DELETE FROM PRODUCTOS WHERE ID_PRODUCTO=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idProducto);

            return ps.executeUpdate() > 0;

        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        return false;
    }

    @Override
    public Producto buscarPorId(int idProducto) {

        String sql = "SELECT * FROM PRODUCTOS WHERE ID_PRODUCTO=?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idProducto);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    Producto p = new Producto();

                    p.setIdProducto(rs.getInt("ID_PRODUCTO"));
                    p.setCodigoProducto(rs.getString("CODIGO_PRODUCTO"));
                    p.setCategoria(rs.getString("CATEGORIA"));
                    p.setNombre(rs.getString("NOMBRE"));
                    p.setUnidadMedida(rs.getString("UNIDAD_MEDIDA"));
                    p.setPrecio(rs.getBigDecimal("PRECIO"));
                    p.setImagen(rs.getString("IMAGEN"));
                    p.setDescripcion(rs.getString("DESCRIPCION"));
                    p.setEstado(EstadoProducto.valueOf(rs.getString("ESTADO")));
                    p.setFechaRegistro(rs.getTimestamp("FECHA_REGISTRO"));

                    return p;
                }

            }

        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        return null;
    }

    @Override
    public List<Producto> listar() {

        List<Producto> lista = new ArrayList<>();

        String sql = "SELECT * FROM PRODUCTOS ORDER BY ID_PRODUCTO";

        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Producto p = new Producto();

                p.setIdProducto(rs.getInt("ID_PRODUCTO"));
                p.setCodigoProducto(rs.getString("CODIGO_PRODUCTO"));
                p.setCategoria(rs.getString("CATEGORIA"));
                p.setNombre(rs.getString("NOMBRE"));
                p.setUnidadMedida(rs.getString("UNIDAD_MEDIDA"));
                p.setPrecio(rs.getBigDecimal("PRECIO"));
                p.setImagen(rs.getString("IMAGEN"));
                p.setDescripcion(rs.getString("DESCRIPCION"));
                p.setEstado(EstadoProducto.valueOf(rs.getString("ESTADO")));
                p.setFechaRegistro(rs.getTimestamp("FECHA_REGISTRO"));

                lista.add(p);
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        return lista;
    }

}