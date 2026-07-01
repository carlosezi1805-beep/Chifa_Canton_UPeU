package Interface;

import Model.Reserva;
import java.util.List;

public interface IReserva {

    boolean registrar(Reserva reserva);

    boolean actualizar(Reserva reserva);

    boolean eliminar(int idReserva);

    Reserva buscarPorId(int idReserva);

    List<Reserva> listar();

}