package Test;

import Dao.BoletaDaoImpl;
import Interface.IBoleta;
import Model.Boleta;
import Model.CondicionPago;
import Model.EstadoBoleta;
import Model.MetodoPago;
import Model.TipoComprobante;
import java.math.BigDecimal;
import java.util.List;

public class Test_Boleta {

    IBoleta dao = new BoletaDaoImpl();

    int idBoletaPrueba = 999;

    public static void main(String[] args) {

        Test_Boleta t = new Test_Boleta();

        //t.testInsert();
        t.testLista();
        //t.testBuscarPorId();
        //t.testUpdate();
        //t.testDelete();
    }

    public void testInsert() {

        Boleta b = new Boleta();

        b.setIdBoleta(idBoletaPrueba);
        b.setIdPedido(1);
        b.setTipoComprobante(TipoComprobante.BOLETA);
        b.setSerie("B001");
        b.setNumero(1);
        b.setCondicionPago(CondicionPago.CONTADO);
        b.setMetodoPago(MetodoPago.EFECTIVO);
        b.setMontoRecibido(new BigDecimal("100.00"));
        b.setVuelto(new BigDecimal("15.00"));
        b.setSubtotal(new BigDecimal("72.03"));
        b.setIgv(new BigDecimal("12.97"));
        b.setTotal(new BigDecimal("85.00"));
        b.setMontoLetras("OCHENTA Y CINCO CON 00/100 SOLES");
        b.setEstado(EstadoBoleta.EMITIDA);

        boolean rpta = dao.registrar(b);

        if (rpta) {
            System.out.println("Boleta registrada correctamente");
        } else {
            System.out.println("Error al registrar boleta");
        }
    }

    public void testLista() {

        List<Boleta> lista = dao.listar();

        System.out.println("LISTA DE BOLETAS");

        for (Boleta b : lista) {

            System.out.println("--------------------------------");
            System.out.println("ID: " + b.getIdBoleta());
            System.out.println("Pedido: " + b.getIdPedido());
            System.out.println("Tipo: " + b.getTipoComprobante());
            System.out.println("Serie: " + b.getSerie());
            System.out.println("Número: " + b.getNumero());
            System.out.println("Fecha: " + b.getFechaEmision());
            System.out.println("Condición: " + b.getCondicionPago());
            System.out.println("Método: " + b.getMetodoPago());
            System.out.println("Subtotal: " + b.getSubtotal());
            System.out.println("IGV: " + b.getIgv());
            System.out.println("Total: " + b.getTotal());
            System.out.println("Monto recibido: " + b.getMontoRecibido());
            System.out.println("Vuelto: " + b.getVuelto());
            System.out.println("Monto letras: " + b.getMontoLetras());
            System.out.println("Estado: " + b.getEstado());
        }
    }

    public void testBuscarPorId() {

        Boleta b = dao.buscarPorId(idBoletaPrueba);

        if (b != null) {

            System.out.println("BOLETA ENCONTRADA");
            System.out.println("ID: " + b.getIdBoleta());
            System.out.println("Pedido: " + b.getIdPedido());
            System.out.println("Total: " + b.getTotal());

        } else {

            System.out.println("No existe la boleta.");
        }
    }

    public void testUpdate() {

        Boleta b = dao.buscarPorId(idBoletaPrueba);

        if (b != null) {

            b.setMetodoPago(MetodoPago.YAPE);
            b.setMontoRecibido(new BigDecimal("90.00"));
            b.setVuelto(new BigDecimal("5.00"));
            b.setEstado(EstadoBoleta.EMITIDA);

            boolean rpta = dao.actualizar(b);

            if (rpta) {
                System.out.println("Boleta actualizada correctamente");
            } else {
                System.out.println("Error al actualizar boleta");
            }

        } else {

            System.out.println("No existe la boleta para actualizar.");
        }
    }

    public void testDelete() {

        boolean rpta = dao.eliminar(idBoletaPrueba);

        if (rpta) {
            System.out.println("Boleta eliminada correctamente");
        } else {
            System.out.println("Error al eliminar boleta");
        }
    }

}