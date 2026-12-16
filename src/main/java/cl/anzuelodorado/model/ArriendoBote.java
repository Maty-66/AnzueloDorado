package cl.anzuelodorado.model;

import java.time.LocalDate;

// Hereda de Contratacion el cliente, la fecha, el estado y las observaciones.
public final class ArriendoBote extends Contratacion {

    public static final int MIN_HORAS = 1;
    public static final int MAX_HORAS = 8;

    private TipoBote tipoBote;
    private int horas;
    private final double descuentoAplicado;

    // Solicitud nueva. Guardamos el descuento que tiene el cliente al contratar.
    public ArriendoBote(String id, Cliente cliente, TipoBote tipoBote,
                        int horas, String observaciones) {
        super(id, cliente, observaciones);
        setTipoBote(tipoBote);
        setHoras(horas);
        this.descuentoAplicado = cliente.obtenerDescuento("bote");
    }

    // Al cargar un arriendo anterior, conservamos su fecha, estado y descuento original.
    public ArriendoBote(String id, Cliente cliente, LocalDate fechaCreacion,
                        EstadoContratacion estado, String observaciones,
                        TipoBote tipoBote, int horas, double descuentoAplicado) {
        super(id, cliente, fechaCreacion, estado, observaciones);
        setTipoBote(tipoBote);
        setHoras(horas);

        // El descuento se guarda como fracción. Por ejemplo, 0.15 equivale al 15 %.
        if (!(descuentoAplicado >= 0.0 && descuentoAplicado <= 1.0)) {
            throw new IllegalArgumentException("El descuento debe estar entre 0 y 1");
        }
        this.descuentoAplicado = descuentoAplicado;
    }

    @Override
    public String getTipoServicio() {
        return "Arriendo de bote";
    }

    @Override
    public String getDetalle() {
        String unidad = (horas == 1) ? " hora" : " horas";
        String detalle = tipoBote.getEtiqueta() + " (" + horas + unidad;
        if (descuentoAplicado > 0) {
            long porcentaje = Math.round(descuentoAplicado * 100);
            detalle += ", " + porcentaje + "% de descuento";
        }
        return detalle + ")";
    }

    // Primero calculamos el valor de todas las horas a la tarifa normal.
    public double calcularSubtotal() {
        return (double) tipoBote.getPrecioPorHora() * horas;
    }

    // Aplicamos el descuento una sola vez y redondeamos al peso más cercano.
    @Override
    public double calcularPrecioTotal() {
        return Math.round(calcularSubtotal() * (1.0 - descuentoAplicado));
    }

    // enUsoActual cuenta solo los botes ocupados del tipo solicitado.
    // El límite personal de dos arriendos se consulta aparte con cliente.puedeArrendar().
    @Override
    public boolean verificarDisponibilidad(int enUsoActual) {
        return enUsoActual >= 0 && enUsoActual < tipoBote.getCapacidadMaxima();
    }

    public TipoBote getTipoBote() {
        return tipoBote;
    }

    public void setTipoBote(TipoBote tipoBote) {
        if (tipoBote == null) {
            throw new IllegalArgumentException("Debes elegir un tipo de bote");
        }
        this.tipoBote = tipoBote;
    }

    public int getHoras() {
        return horas;
    }

    public void setHoras(int horas) {
        if (horas < MIN_HORAS) {
            throw new IllegalArgumentException("El arriendo debe durar al menos una hora");
        }
        if (horas > MAX_HORAS) {
            throw new IllegalArgumentException("El arriendo puede durar hasta " + MAX_HORAS + " horas");
        }
        this.horas = horas;
    }

    public double getDescuentoAplicado() {
        return descuentoAplicado;
    }
}
