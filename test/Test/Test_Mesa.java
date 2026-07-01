package Test;

import Dao.MesaDaoImpl;
import Interface.IMesa;
import Model.EstadoMesa;
import Model.Mesa;
import java.util.List;

public class Test_Mesa {

    IMesa dao = new MesaDaoImpl();

    int idMesaPrueba = 999;

    public static void main(String[] args) {

        Test_Mesa t = new Test_Mesa();

        //t.testInsert();
        t.testLista();
        //t.testBuscarPorId();
        //t.testUpdate();
        //t.testDelete();
    }

    public void testInsert() {

        Mesa m = new Mesa();

        m.setIdMesa(idMesaPrueba);
        m.setCodigoMesa("M999");
        m.setCapacidad(4);
        m.setEstado(EstadoMesa.DISPONIBLE);

        boolean rpta = dao.registrar(m);

        if (rpta) {
            System.out.println("Mesa registrada correctamente");
        } else {
            System.out.println("Error al registrar mesa");
        }
    }

    public void testLista() {

        List<Mesa> lista = dao.listar();

        System.out.println("LISTA DE MESAS");

        for (Mesa m : lista) {

            System.out.println("----------------------------");
            System.out.println("ID: " + m.getIdMesa());
            System.out.println("Código: " + m.getCodigoMesa());
            System.out.println("Capacidad: " + m.getCapacidad());
            System.out.println("Estado: " + m.getEstado());
            System.out.println("Fecha Registro: " + m.getFechaRegistro());
        }
    }

    public void testBuscarPorId() {

        Mesa m = dao.buscarPorId(idMesaPrueba);

        if (m != null) {

            System.out.println("MESA ENCONTRADA");
            System.out.println("ID: " + m.getIdMesa());
            System.out.println("Código: " + m.getCodigoMesa());
            System.out.println("Capacidad: " + m.getCapacidad());
            System.out.println("Estado: " + m.getEstado());

        } else {

            System.out.println("No existe la mesa.");
        }
    }

    public void testUpdate() {

        Mesa m = dao.buscarPorId(idMesaPrueba);

        if (m != null) {

            m.setCodigoMesa("M1000");
            m.setCapacidad(6);
            m.setEstado(EstadoMesa.RESERVADA);

            boolean rpta = dao.actualizar(m);

            if (rpta) {
                System.out.println("Mesa actualizada correctamente");
            } else {
                System.out.println("Error al actualizar mesa");
            }

        } else {

            System.out.println("No existe la mesa para actualizar.");
        }
    }

    public void testDelete() {

        boolean rpta = dao.eliminar(idMesaPrueba);

        if (rpta) {
            System.out.println("Mesa eliminada correctamente");
        } else {
            System.out.println("Error al eliminar mesa");
        }
    }

}