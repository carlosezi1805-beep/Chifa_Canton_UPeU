package Test;

import Dao.ReservaDaoImpl;
import Interface.IReserva;
import Model.EstadoReserva;
import Model.Reserva;
import java.sql.Date;
import java.util.List;

public class Test_Reserva {

    IReserva dao = new ReservaDaoImpl();
    int idReservaPrueba = 999;

    public static void main(String[] args) {
        Test_Reserva t = new Test_Reserva();
        //t.testInsert();
        t.testLista();
        //t.testBuscarPorId();
        //t.testUpdate();
        //t.testDelete();
    }

    public void testInsert() {
        Reserva r = new Reserva();
        r.setIdReserva(idReservaPrueba);
        r.setIdCliente(1);
        r.setIdMesa(1);
        r.setFechaReserva(Date.valueOf("2026-07-15"));
        r.setHoraReserva("19:30");
        r.setCantidadPersonas(4);
        r.setEstado(EstadoReserva.PENDIENTE);

        boolean rpta = dao.registrar(r);
        if (rpta) {
            System.out.println("Reserva registrada correctamente");
        } else {
            System.out.println("Error al registrar reserva");
        }
    }

    public void testLista() {
        List<Reserva> lista = dao.listar();
        System.out.println("LISTA DE RESERVAS");
        for (Reserva r : lista) {
            System.out.println("----------------------------");
            System.out.println("ID: " + r.getIdReserva());
            System.out.println("Cliente: " + r.getIdCliente());
            System.out.println("Mesa: " + r.getIdMesa());
            System.out.println("Fecha Reserva: " + r.getFechaReserva());
            System.out.println("Hora Reserva: " + r.getHoraReserva());
            System.out.println("Cantidad Personas: " + r.getCantidadPersonas());
            System.out.println("Estado: " + r.getEstado());
            System.out.println("Fecha Creación: " + r.getFechaCreacion());
        }
    }

    public void testBuscarPorId() {
        Reserva r = dao.buscarPorId(idReservaPrueba);
        if (r != null) {
            System.out.println("RESERVA ENCONTRADA");
            System.out.println("ID: " + r.getIdReserva());
            System.out.println("Cliente: " + r.getIdCliente());
            System.out.println("Mesa: " + r.getIdMesa());
            System.out.println("Estado: " + r.getEstado());
        } else {
            System.out.println("No existe la reserva.");
        }
    }

    public void testUpdate() {
        Reserva r = dao.buscarPorId(idReservaPrueba);
        if (r != null) {
            r.setCantidadPersonas(6);
            r.setHoraReserva("20:00");
            r.setEstado(EstadoReserva.CONFIRMADA);

            boolean rpta = dao.actualizar(r);
            if (rpta) {
                System.out.println("Reserva actualizada correctamente");
            } else {
                System.out.println("Error al actualizar reserva");
            }
        } else {
            System.out.println("No existe la reserva para actualizar.");
        }
    }

    public void testDelete() {
        boolean rpta = dao.eliminar(idReservaPrueba);
        if (rpta) {
            System.out.println("Reserva eliminada correctamente");
        } else {
            System.out.println("Error al eliminar reserva");
        }
    }
}