package Test;

import Dao.UsuarioDaoImpl;
import Interface.IUsuario;
import Model.EstadoUsuario;
import Model.Rol;
import Model.Usuario;
import java.util.List;

public class Test_Usuario {

    IUsuario dao = new UsuarioDaoImpl();
    int idUsuarioPrueba = 999;

    public static void main(String[] args) {
        Test_Usuario t = new Test_Usuario();
        //t.testInsert();
        t.testLista();
        //t.testBuscarPorId();
        //t.testUpdate();
        //t.testDelete();
        //t.testValidarLogin();
    }

    public void testInsert() {
        Usuario u = new Usuario();
        u.setIdUsuario(idUsuarioPrueba);
        u.setNombresCompletos("Usuario de Prueba");
        u.setNombreUsuario("usuarioprueba");
        u.setContrasena("clave123");
        u.setRol(Rol.ADMINISTRADOR);
        u.setEstado(EstadoUsuario.ACTIVO);

        boolean rpta = dao.registrar(u);
        if (rpta) {
            System.out.println("Usuario registrado correctamente");
        } else {
            System.out.println("Error al registrar usuario");
        }
    }

    public void testLista() {
        List<Usuario> lista = dao.listar();
        System.out.println("LISTA DE USUARIOS");
        for (Usuario u : lista) {
            System.out.println("----------------------------");
            System.out.println("ID: " + u.getIdUsuario());
            System.out.println("Nombres Completos: " + u.getNombresCompletos());
            System.out.println("Nombre Usuario: " + u.getNombreUsuario());
            System.out.println("Contraseña: " + u.getContrasena());
            System.out.println("Rol: " + u.getRol());
            System.out.println("Estado: " + u.getEstado());
            System.out.println("Fecha Registro: " + u.getFechaRegistro());
        }
    }

    public void testBuscarPorId() {
        Usuario u = dao.buscarPorId(idUsuarioPrueba);
        if (u != null) {
            System.out.println("USUARIO ENCONTRADO");
            System.out.println("ID: " + u.getIdUsuario());
            System.out.println("Nombre Usuario: " + u.getNombreUsuario());
            System.out.println("Rol: " + u.getRol());
            System.out.println("Estado: " + u.getEstado());
        } else {
            System.out.println("No existe el usuario.");
        }
    }

    public void testUpdate() {
        Usuario u = dao.buscarPorId(idUsuarioPrueba);
        if (u != null) {
            u.setNombresCompletos("Usuario Actualizado");
            u.setContrasena("nuevaClave456");
            u.setRol(Rol.MESERO);
            u.setEstado(EstadoUsuario.INACTIVO);

            boolean rpta = dao.actualizar(u);
            if (rpta) {
                System.out.println("Usuario actualizado correctamente");
            } else {
                System.out.println("Error al actualizar usuario");
            }
        } else {
            System.out.println("No existe el usuario para actualizar.");
        }
    }

    public void testDelete() {
        boolean rpta = dao.eliminar(idUsuarioPrueba);
        if (rpta) {
            System.out.println("Usuario eliminado correctamente");
        } else {
            System.out.println("Error al eliminar usuario");
        }
    }

    public void testValidarLogin() {
        Usuario u = dao.validarLogin("usuarioprueba", "clave123");
        if (u != null) {
            System.out.println("LOGIN VÁLIDO");
            System.out.println("ID: " + u.getIdUsuario());
            System.out.println("Nombres Completos: " + u.getNombresCompletos());
            System.out.println("Rol: " + u.getRol());
        } else {
            System.out.println("Login inválido");
        }
    }
}
