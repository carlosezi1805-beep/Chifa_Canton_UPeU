package Interface;

import Model.Usuario;
import java.util.List;

public interface IUsuario {

    boolean registrar(Usuario usuario);

    boolean actualizar(Usuario usuario);

    boolean eliminar(int idUsuario);

    Usuario buscarPorId(int idUsuario);

    List<Usuario> listar();
    
    Usuario validarLogin(String nombreUsuario, String contrasena);

}