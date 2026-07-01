package Test;

import Dao.ProductoDaoImpl;
import Interface.IProducto;
import Model.EstadoProducto;
import Model.Producto;
import java.math.BigDecimal;
import java.util.List;

public class Test_Producto {

    IProducto dao = new ProductoDaoImpl();
    int idProductoPrueba = 999;

    public static void main(String[] args) {
        Test_Producto t = new Test_Producto();
        //t.testInsert();
        t.testLista();
        //t.testBuscarPorId();
        //t.testUpdate();
        //t.testDelete();
    }

    public void testInsert() {
        Producto p = new Producto();
        p.setIdProducto(idProductoPrueba);
        p.setCodigoProducto("PROD999");
        p.setCategoria("Bebidas");
        p.setNombre("Gaseosa 500ml");
        p.setUnidadMedida("Unidad");
        p.setPrecio(new BigDecimal("3.50"));
        p.setImagen("gaseosa.jpg");
        p.setDescripcion("Producto de prueba");
        p.setEstado(EstadoProducto.ACTIVO);

        boolean rpta = dao.registrar(p);
        if (rpta) {
            System.out.println("Producto registrado correctamente");
        } else {
            System.out.println("Error al registrar producto");
        }
    }

    public void testLista() {
        List<Producto> lista = dao.listar();
        System.out.println("LISTA DE PRODUCTOS");
        for (Producto p : lista) {
            System.out.println("----------------------------");
            System.out.println("ID: " + p.getIdProducto());
            System.out.println("Código: " + p.getCodigoProducto());
            System.out.println("Categoría: " + p.getCategoria());
            System.out.println("Nombre: " + p.getNombre());
            System.out.println("Unidad Medida: " + p.getUnidadMedida());
            System.out.println("Precio: " + p.getPrecio());
            System.out.println("Imagen: " + p.getImagen());
            System.out.println("Descripción: " + p.getDescripcion());
            System.out.println("Estado: " + p.getEstado());
            System.out.println("Fecha Registro: " + p.getFechaRegistro());
        }
    }

    public void testBuscarPorId() {
        Producto p = dao.buscarPorId(idProductoPrueba);
        if (p != null) {
            System.out.println("PRODUCTO ENCONTRADO");
            System.out.println("ID: " + p.getIdProducto());
            System.out.println("Nombre: " + p.getNombre());
            System.out.println("Precio: " + p.getPrecio());
            System.out.println("Estado: " + p.getEstado());
        } else {
            System.out.println("No existe el producto.");
        }
    }

    public void testUpdate() {
        Producto p = dao.buscarPorId(idProductoPrueba);
        if (p != null) {
            p.setNombre("Gaseosa 1L");
            p.setPrecio(new BigDecimal("6.00"));
            p.setEstado(EstadoProducto.INACTIVO);
            p.setDescripcion("Producto actualizado");

            boolean rpta = dao.actualizar(p);
            if (rpta) {
                System.out.println("Producto actualizado correctamente");
            } else {
                System.out.println("Error al actualizar producto");
            }
        } else {
            System.out.println("No existe el producto para actualizar.");
        }
    }

    public void testDelete() {
        boolean rpta = dao.eliminar(idProductoPrueba);
        if (rpta) {
            System.out.println("Producto eliminado correctamente");
        } else {
            System.out.println("Error al eliminar producto");
        }
    }
}