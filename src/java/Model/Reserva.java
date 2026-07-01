package Model;

import java.sql.Date;
import java.sql.Timestamp;

public class Reserva {

    private int idReserva;
    private int idCliente;
    private int idMesa;
    private Date fechaReserva;
    private String horaReserva;
    private int cantidadPersonas;
    private EstadoReserva estado;
    private Timestamp fechaCreacion;

    public Reserva() {
    }

    public Reserva(int idReserva, int idCliente, int idMesa,
            Date fechaReserva, String horaReserva,
            int cantidadPersonas, EstadoReserva estado,
            Timestamp fechaCreacion) {

        this.idReserva = idReserva;
        this.idCliente = idCliente;
        this.idMesa = idMesa;
        this.fechaReserva = fechaReserva;
        this.horaReserva = horaReserva;
        this.cantidadPersonas = cantidadPersonas;
        this.estado = estado;
        this.fechaCreacion = fechaCreacion;
    }

    public int getIdReserva() {
        return idReserva;
    }

    public void setIdReserva(int idReserva) {
        this.idReserva = idReserva;
    }

    public int getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(int idCliente) {
        this.idCliente = idCliente;
    }

    public int getIdMesa() {
        return idMesa;
    }

    public void setIdMesa(int idMesa) {
        this.idMesa = idMesa;
    }

    public Date getFechaReserva() {
        return fechaReserva;
    }

    public void setFechaReserva(Date fechaReserva) {
        this.fechaReserva = fechaReserva;
    }

    public String getHoraReserva() {
        return horaReserva;
    }

    public void setHoraReserva(String horaReserva) {
        this.horaReserva = horaReserva;
    }

    public int getCantidadPersonas() {
        return cantidadPersonas;
    }

    public void setCantidadPersonas(int cantidadPersonas) {
        this.cantidadPersonas = cantidadPersonas;
    }

    public EstadoReserva getEstado() {
        return estado;
    }

    public void setEstado(EstadoReserva estado) {
        this.estado = estado;
    }

    public Timestamp getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Timestamp fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

}