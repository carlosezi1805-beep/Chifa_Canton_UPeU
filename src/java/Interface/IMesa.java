package Interface;

import Model.Mesa;
import java.util.List;

public interface IMesa {

    boolean registrar(Mesa mesa);

    boolean actualizar(Mesa mesa);

    boolean eliminar(int idMesa);

    Mesa buscarPorId(int idMesa);

    List<Mesa> listar();
}