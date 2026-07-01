package Interface;

import Model.Cliente;
import java.util.List;

public interface ICliente {

    boolean registrar(Cliente cliente);

    boolean actualizar(Cliente cliente);

    boolean eliminar(int idCliente);

    Cliente buscarPorId(int idCliente);

    List<Cliente> listar();
}