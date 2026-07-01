    package Model;

    import java.sql.Timestamp;

    public class Mesa {

        private int idMesa;
        private String codigoMesa;
        private int capacidad;
        private EstadoMesa estado;
        private Timestamp fechaRegistro;

        public Mesa() {
        }

        public Mesa(int idMesa, String codigoMesa, int capacidad, EstadoMesa estado, Timestamp fechaRegistro) {
            this.idMesa = idMesa;
            this.codigoMesa = codigoMesa;
            this.capacidad = capacidad;
            this.estado = estado;
            this.fechaRegistro = fechaRegistro;
        }

        public int getIdMesa() {
            return idMesa;
        }

        public void setIdMesa(int idMesa) {
            this.idMesa = idMesa;
        }

        public String getCodigoMesa() {
            return codigoMesa;
        }

        public void setCodigoMesa(String codigoMesa) {
            this.codigoMesa = codigoMesa;
        }

        public int getCapacidad() {
            return capacidad;
        }

        public void setCapacidad(int capacidad) {
            this.capacidad = capacidad;
        }

        public EstadoMesa getEstado() {
            return estado;
        }

        public void setEstado(EstadoMesa estado) {
            this.estado = estado;
        }

        public Timestamp getFechaRegistro() {
            return fechaRegistro;
        }

        public void setFechaRegistro(Timestamp fechaRegistro) {
            this.fechaRegistro = fechaRegistro;
        }


    }   