package cl.anzuelodorado.model;

import java.time.LocalDate;

// Clase base para las suscripciones, los arriendos de botes y las ventas.
public abstract class Contratacion implements Contratable {

    // Una vez creada la contratación, estos tres datos quedan fijos.
    private final String id;
    private final Cliente cliente;
    private final LocalDate fechaCreacion;

    private EstadoContratacion estado;
    private String observaciones;

    // Las clases hijas usan este constructor al crear una contratación nueva.
    protected Contratacion(String id, Cliente cliente, String observaciones) {
        this(id, cliente, LocalDate.now(), EstadoContratacion.PENDIENTE, observaciones);
    }

    // Este constructor también permite recuperar una contratación ya guardada.
    protected Contratacion(String id, Cliente cliente, LocalDate fechaCreacion,
                           EstadoContratacion estado, String observaciones) {
        if (id == null) {
            throw new IllegalArgumentException("El identificador es obligatorio");
        }
        if (id.isBlank()) {
            throw new IllegalArgumentException("El identificador está vacío");
        }
        if (cliente == null) {
            throw new IllegalArgumentException("Debes indicar un cliente");
        }
        if (fechaCreacion == null) {
            throw new IllegalArgumentException("La fecha de creación es obligatoria");
        }
        if (estado == null) {
            throw new IllegalArgumentException("El estado es obligatorio");
        }

        this.id = id.strip();
        this.cliente = cliente;
        this.fechaCreacion = fechaCreacion;
        this.estado = estado;
        this.observaciones = limpiarObservaciones(observaciones);
    }

    // Los dos estados finales cierran la contratación.
    public boolean estaActiva() {
        return estado != EstadoContratacion.FINALIZADO
                && estado != EstadoContratacion.CANCELADO;
    }

    // Las etapas se indican explícitamente para que el orden del enum no afecte la regla.
    private static int etapa(EstadoContratacion estado) {
        return switch (estado) {
            case PENDIENTE -> 1;
            case CONFIRMADO -> 2;
            case EN_EJECUCION -> 3;
            case FINALIZADO, CANCELADO -> 4;
        };
    }

    // Todos los servicios usan la misma regla para cambiar de estado.
    @Override
    public void actualizarEstado(EstadoContratacion nuevoEstado) {
        if (nuevoEstado == null) {
            throw new IllegalArgumentException("Debes indicar un nuevo estado");
        }
        if (!estaActiva()) {
            throw new IllegalStateException("La contratación ya está cerrada");
        }

        // Se puede avanzar o cancelar desde cualquier etapa activa.
        if (etapa(nuevoEstado) <= etapa(estado)) {
            throw new IllegalStateException("No se puede pasar de " + estado + " a " + nuevoEstado);
        }

        this.estado = nuevoEstado;
    }

    // Cada clase hija define cómo calcula su precio y comprueba sus cupos.
    @Override
    public abstract double calcularPrecioTotal();

    @Override
    public abstract boolean verificarDisponibilidad(int enUsoActual);

    // Cada servicio también describe qué se contrató.
    public abstract String getTipoServicio();

    public abstract String getDetalle();

    public String getId() {
        return id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public LocalDate getFechaCreacion() {
        return fechaCreacion;
    }

    public EstadoContratacion getEstado() {
        return estado;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = limpiarObservaciones(observaciones);
    }

    private static String limpiarObservaciones(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.strip();
    }

    @Override
    public String toString() {
        return id + " - " + getTipoServicio() + " - " + cliente.getNombre() + " - " + estado;
    }
}