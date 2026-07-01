package Interface;

import Model.Pedido;
import Model.MetodoPago;
import Model.EstadoPedido;
import Model.EstadoPago;
import java.math.BigDecimal;
import java.util.List;

public interface IPedido {

    boolean registrar(Pedido pedido);

    boolean actualizar(Pedido pedido);

    boolean confirmarPagoYGenerarBoleta(int idPedido, MetodoPago metodoPago, BigDecimal montoRecibido);

    boolean actualizarEstadoPedido(int idPedido, EstadoPedido estado);

    boolean actualizarEstadoPago(int idPedido, EstadoPago estadoPago);

    boolean eliminar(int idPedido);

    Pedido buscarPorId(int idPedido);

    Pedido buscarPropio(int idPedido, String telefono, String numeroDocumento);

    List<Pedido> listar();

}