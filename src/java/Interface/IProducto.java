package Interface;

import Model.Producto;
import java.util.List;

public interface IProducto {

    boolean registrar(Producto producto);

    boolean actualizar(Producto producto);

    boolean eliminar(int idProducto);

    Producto buscarPorId(int idProducto);

    List<Producto> listar();
}