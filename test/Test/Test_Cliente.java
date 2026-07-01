package Test;

import Dao.ClienteDaoImpl;
import Interface.ICliente;
import Model.Cliente;
import java.util.List;

public class Test_Cliente {

    ICliente dao = new ClienteDaoImpl();

    String documentoPrueba = "99999999";

    public static void main(String[] args) {

        Test_Cliente t = new Test_Cliente();

        //t.testInsert();
        t.testLista();
        //t.testBuscarPorId();
        //t.testUpdate();
        //t.testDelete();
    }

    public void testInsert() {

        Cliente c = new Cliente();

        c.setIdCliente(999);
        c.setTipoDocumento("DNI");
        c.setNumeroDocumento(documentoPrueba);
        c.setNombresCompletos("Cliente de Prueba");
        c.setEmail("cliente@gmail.com");
        c.setTelefono("999999999");
        c.setDireccion("Av. Prueba");

        boolean rpta = dao.registrar(c);

        if (rpta)
            System.out.println("Cliente registrado");
        else
            System.out.println("Error");
    }

    public void testLista() {

        List<Cliente> lista = dao.listar();

        for (Cliente c : lista) {

            System.out.println("----------------------");
            System.out.println(c.getIdCliente());
            System.out.println(c.getTipoDocumento());
            System.out.println(c.getNumeroDocumento());
            System.out.println(c.getNombresCompletos());
            System.out.println(c.getEmail());
            System.out.println(c.getTelefono());
            System.out.println(c.getDireccion());
            System.out.println(c.getFechaRegistro());
        }

    }

    public void testBuscarPorId() {

        Cliente c = dao.buscarPorId(999);

        if (c != null) {

            System.out.println(c.getNombresCompletos());

        } else {

            System.out.println("No existe");
        }

    }

    public void testUpdate() {

        Cliente c = dao.buscarPorId(999);

        if (c != null) {

            c.setNombresCompletos("Cliente Actualizado");
            c.setTelefono("987654321");

            boolean rpta = dao.actualizar(c);

            System.out.println(rpta ? "Actualizado" : "Error");
        }

    }

    public void testDelete() {

        boolean rpta = dao.eliminar(999);

        System.out.println(rpta ? "Eliminado" : "Error");

    }

}