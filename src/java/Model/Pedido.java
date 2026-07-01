package Model;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;

public class Pedido {

    private int idPedido;
    private int idCliente;
    private int idUsuario;
    private int idMesa;
    private CanalPedido tipoAtencion;
    private BigDecimal total;
    private EstadoPedido estado;
    private EstadoPago estadoPago;
    private String observacion;
    private Timestamp fechaPedido;
    private int idReserva;
    private List<DetallePedido> detalles;

    // Campos de apoyo del backend. No existen como columnas en PEDIDOS.
    // Sirven para generar la boleta interna cuando corresponda.
    private boolean generarBoleta;
    private MetodoPago metodoPagoBoleta;
    private BigDecimal montoRecibido;
    private String direccionDelivery;

    public Pedido() {
    }

    public Pedido(int idPedido, int idCliente, int idUsuario,
            int idMesa, CanalPedido tipoAtencion,
            BigDecimal total, EstadoPedido estado,
            EstadoPago estadoPago, String observacion,
            Timestamp fechaPedido, int idReserva) {

        this.idPedido = idPedido;
        this.idCliente = idCliente;
        this.idUsuario = idUsuario;
        this.idMesa = idMesa;
        this.tipoAtencion = tipoAtencion;
        this.total = total;
        this.estado = estado;
        this.estadoPago = estadoPago;
        this.observacion = observacion;
        this.fechaPedido = fechaPedido;
        this.idReserva = idReserva;
    }

    public Pedido(int idPedido, int idCliente, int idUsuario,
            int idMesa, CanalPedido tipoAtencion,
            BigDecimal total, EstadoPedido estado,
            EstadoPago estadoPago, String observacion,
            Timestamp fechaPedido, int idReserva,
            List<DetallePedido> detalles) {

        this.idPedido = idPedido;
        this.idCliente = idCliente;
        this.idUsuario = idUsuario;
        this.idMesa = idMesa;
        this.tipoAtencion = tipoAtencion;
        this.total = total;
        this.estado = estado;
        this.estadoPago = estadoPago;
        this.observacion = observacion;
        this.fechaPedido = fechaPedido;
        this.idReserva = idReserva;
        this.detalles = detalles;
    }

    public int getIdPedido() { return idPedido; }

    public void setIdPedido(int idPedido) { this.idPedido = idPedido; }

    public int getIdCliente() { return idCliente; }

    public void setIdCliente(int idCliente) { this.idCliente = idCliente; }

    public int getIdUsuario() { return idUsuario; }

    public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }

    public int getIdMesa() { return idMesa; }

    public void setIdMesa(int idMesa) { this.idMesa = idMesa; }

    public CanalPedido getTipoAtencion() { return tipoAtencion; }

    public void setTipoAtencion(CanalPedido tipoAtencion) { this.tipoAtencion = tipoAtencion; }

    public BigDecimal getTotal() { return total; }

    public void setTotal(BigDecimal total) { this.total = total; }

    public EstadoPedido getEstado() { return estado; }

    public void setEstado(EstadoPedido estado) { this.estado = estado; }

    public EstadoPago getEstadoPago() { return estadoPago; }

    public void setEstadoPago(EstadoPago estadoPago) { this.estadoPago = estadoPago; }

    public String getObservacion() { return observacion; }

    public void setObservacion(String observacion) { this.observacion = observacion; }

    public Timestamp getFechaPedido() { return fechaPedido; }

    public void setFechaPedido(Timestamp fechaPedido) { this.fechaPedido = fechaPedido; }

    public int getIdReserva() { return idReserva; }

    public void setIdReserva(int idReserva) { this.idReserva = idReserva; }

    public List<DetallePedido> getDetalles() { return detalles; }

    public void setDetalles(List<DetallePedido> detalles) { this.detalles = detalles; }

    public boolean isGenerarBoleta() { return generarBoleta; }

    public void setGenerarBoleta(boolean generarBoleta) { this.generarBoleta = generarBoleta; }

    public MetodoPago getMetodoPagoBoleta() { return metodoPagoBoleta; }

    public void setMetodoPagoBoleta(MetodoPago metodoPagoBoleta) { this.metodoPagoBoleta = metodoPagoBoleta; }

    public BigDecimal getMontoRecibido() { return montoRecibido; }

    public void setMontoRecibido(BigDecimal montoRecibido) { this.montoRecibido = montoRecibido; }

    public String getDireccionDelivery() { return direccionDelivery; }

    public void setDireccionDelivery(String direccionDelivery) { this.direccionDelivery = direccionDelivery; }

}
