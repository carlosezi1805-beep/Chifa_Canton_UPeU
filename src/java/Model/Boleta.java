package Model;

import java.math.BigDecimal;
import java.sql.Timestamp;

public class Boleta {

    private int idBoleta;
    private int idPedido;
    private TipoComprobante tipoComprobante;
    private String serie;
    private int numero;
    private Timestamp fechaEmision;
    private CondicionPago condicionPago;
    private MetodoPago metodoPago;
    private BigDecimal montoRecibido;
    private BigDecimal vuelto;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private String montoLetras;
    private EstadoBoleta estado;

    public Boleta() {
    }

    public Boleta(int idBoleta, int idPedido,
            TipoComprobante tipoComprobante,
            String serie, int numero,
            Timestamp fechaEmision,
            CondicionPago condicionPago,
            MetodoPago metodoPago,
            BigDecimal montoRecibido,
            BigDecimal vuelto,
            BigDecimal subtotal,
            BigDecimal igv,
            BigDecimal total,
            String montoLetras,
            EstadoBoleta estado) {

        this.idBoleta = idBoleta;
        this.idPedido = idPedido;
        this.tipoComprobante = tipoComprobante;
        this.serie = serie;
        this.numero = numero;
        this.fechaEmision = fechaEmision;
        this.condicionPago = condicionPago;
        this.metodoPago = metodoPago;
        this.montoRecibido = montoRecibido;
        this.vuelto = vuelto;
        this.subtotal = subtotal;
        this.igv = igv;
        this.total = total;
        this.montoLetras = montoLetras;
        this.estado = estado;
    }

    public int getIdBoleta() {
        return idBoleta;
    }

    public void setIdBoleta(int idBoleta) {
        this.idBoleta = idBoleta;
    }

    public int getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(int idPedido) {
        this.idPedido = idPedido;
    }

    public TipoComprobante getTipoComprobante() {
        return tipoComprobante;
    }

    public void setTipoComprobante(TipoComprobante tipoComprobante) {
        this.tipoComprobante = tipoComprobante;
    }

    public String getSerie() {
        return serie;
    }

    public void setSerie(String serie) {
        this.serie = serie;
    }

    public int getNumero() {
        return numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public Timestamp getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(Timestamp fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public CondicionPago getCondicionPago() {
        return condicionPago;
    }

    public void setCondicionPago(CondicionPago condicionPago) {
        this.condicionPago = condicionPago;
    }

    public MetodoPago getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(MetodoPago metodoPago) {
        this.metodoPago = metodoPago;
    }

    public BigDecimal getMontoRecibido() {
        return montoRecibido;
    }

    public void setMontoRecibido(BigDecimal montoRecibido) {
        this.montoRecibido = montoRecibido;
    }

    public BigDecimal getVuelto() {
        return vuelto;
    }

    public void setVuelto(BigDecimal vuelto) {
        this.vuelto = vuelto;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getIgv() {
        return igv;
    }

    public void setIgv(BigDecimal igv) {
        this.igv = igv;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getMontoLetras() {
        return montoLetras;
    }

    public void setMontoLetras(String montoLetras) {
        this.montoLetras = montoLetras;
    }

    public EstadoBoleta getEstado() {
        return estado;
    }

    public void setEstado(EstadoBoleta estado) {
        this.estado = estado;
    }

}
