package Test;

import Dao.PedidoDaoImpl;
import Interface.IPedido;
import Model.CanalPedido;
import Model.EstadoPago;
import Model.EstadoPedido;
import Model.Pedido;
import java.math.BigDecimal;
import java.util.List;

public class Test_Pedido {

    IPedido dao = new PedidoDaoImpl();

    int idPedidoPrueba = 999;

    public static void main(String[] args) {

        Test_Pedido t = new Test_Pedido();

        //t.testInsert();
        t.testLista();
        //t.testBuscarPorId();
        //t.testUpdate();
        //t.testDelete();
    }

    public void testInsert() {

        Pedido p = new Pedido();

        p.setIdPedido(idPedidoPrueba);
        p.setIdCliente(1);
        p.setIdUsuario(1);
        p.setIdMesa(1);
        p.setTipoAtencion(CanalPedido.MESA);
        p.setTotal(new BigDecimal("85.50"));
        p.setEstado(EstadoPedido.PENDIENTE);
        p.setEstadoPago(EstadoPago.PENDIENTE);
        p.setObservacion("Pedido de prueba");
        p.setIdReserva(1);

        boolean rpta = dao.registrar(p);

        if (rpta) {
            System.out.println("Pedido registrado correctamente");
        } else {
            System.out.println("Error al registrar pedido");
        }
    }

    public void testLista() {

        List<Pedido> lista = dao.listar();

        System.out.println("LISTA DE PEDIDOS");

        for (Pedido p : lista) {

            System.out.println("----------------------------");
            System.out.println("ID: " + p.getIdPedido());
            System.out.println("Cliente: " + p.getIdCliente());
            System.out.println("Usuario: " + p.getIdUsuario());
            System.out.println("Mesa: " + p.getIdMesa());
            System.out.println("Tipo Atención: " + p.getTipoAtencion());
            System.out.println("Total: " + p.getTotal());
            System.out.println("Estado: " + p.getEstado());
            System.out.println("Estado Pago: " + p.getEstadoPago());
            System.out.println("Observación: " + p.getObservacion());
            System.out.println("Fecha Pedido: " + p.getFechaPedido());
            System.out.println("Reserva: " + p.getIdReserva());
        }
    }

    public void testBuscarPorId() {

        Pedido p = dao.buscarPorId(idPedidoPrueba);

        if (p != null) {

            System.out.println("PEDIDO ENCONTRADO");
            System.out.println("ID: " + p.getIdPedido());
            System.out.println("Cliente: " + p.getIdCliente());
            System.out.println("Total: " + p.getTotal());
            System.out.println("Estado: " + p.getEstado());

        } else {

            System.out.println("No existe el pedido.");
        }
    }

    public void testUpdate() {

        Pedido p = dao.buscarPorId(idPedidoPrueba);

        if (p != null) {

            p.setTipoAtencion(CanalPedido.DELIVERY);
            p.setTotal(new BigDecimal("120.00"));
            p.setEstado(EstadoPedido.PREPARANDO);
            p.setEstadoPago(EstadoPago.PAGADO);
            p.setObservacion("Pedido actualizado");

            boolean rpta = dao.actualizar(p);

            if (rpta) {
                System.out.println("Pedido actualizado correctamente");
            } else {
                System.out.println("Error al actualizar pedido");
            }

        } else {

            System.out.println("No existe el pedido para actualizar.");
        }
    }

    public void testDelete() {

        boolean rpta = dao.eliminar(idPedidoPrueba);

        if (rpta) {
            System.out.println("Pedido eliminado correctamente");
        } else {
            System.out.println("Error al eliminar pedido");
        }
    }

}