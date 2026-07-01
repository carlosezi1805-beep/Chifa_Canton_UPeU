package Interface;

import Model.Boleta;
import java.util.List;

public interface IBoleta {

    boolean registrar(Boleta boleta);

    boolean actualizar(Boleta boleta);

    boolean eliminar(int idBoleta);

    Boleta buscarPorId(int idBoleta);

    List<Boleta> listar();

}