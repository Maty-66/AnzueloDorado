package cl.anzuelodorado.model;

import java.time.LocalDate;

// Hereda de Contratacion los datos del cliente, la fecha y el manejo del estado.
public final class Suscripcion extends Contratacion {

    public static final int MIN_MESES = 1;
    public static final int MAX_MESES = 12;

    private TipoPlan tipoPlan;
    private int meses;

    // Crea una solicitud pendiente. El club debe comprobar los cupos antes de activar el plan.
    public Suscripcion(String id, Cliente cliente, TipoPlan tipoPlan, int meses, String observaciones) {
        super(id, cliente, observaciones); // El constructor de Contratacion asigna la fecha de hoy.
        setTipoPlan(tipoPlan);
        setMeses(meses);
    }

    // Al recuperar una suscripción guardada, se conservan su fecha y su estado.
    public Suscripcion(String id, Cliente cliente, LocalDate fechaCreacion,
                       EstadoContratacion estado, String observaciones, TipoPlan tipoPlan, int meses) {
        super(id, cliente, fechaCreacion, estado, observaciones);
        setTipoPlan(tipoPlan);
        setMeses(meses);
    }

    // Estos cuatro métodos completan lo que la clase padre dejó pendiente.
    @Override
    public String getTipoServicio() {
        return "Suscripción";
    }

    @Override
    public String getDetalle() {
        String unidad = (meses == 1) ? " mes" : " meses";
        return "Plan " + tipoPlan.getEtiqueta() + " (" + meses + unidad + ")";
    }

    @Override
    public double calcularPrecioTotal() {
        return (double) tipoPlan.getPrecioMensual() * meses;
    }

    // enUsoActual cuenta los cupos ocupados del mismo plan.
    @Override
    public boolean verificarDisponibilidad(int enUsoActual) {
        return enUsoActual >= 0 && enUsoActual < tipoPlan.getCapacidadMaxima();
    }

    // Usa la fecha de creación original, incluso al cargar la suscripción otro día.
    public LocalDate getFechaTermino() {
        return getFechaCreacion().plusMonths(meses);
    }

    public TipoPlan getTipoPlan() {
        return tipoPlan;
    }

    public void setTipoPlan(TipoPlan tipoPlan) {
        if (tipoPlan == null) {
            throw new IllegalArgumentException("Debes elegir un plan");
        }
        if (!tipoPlan.esContratable()) {
            throw new IllegalArgumentException("Elige Básica, Premium o VIP");
        }
        this.tipoPlan = tipoPlan;
    }

    public int getMeses() {
        return meses;
    }

    public void setMeses(int meses) {
        if (meses < MIN_MESES) {
            throw new IllegalArgumentException("La duración mínima es de un mes");
        }
        if (meses > MAX_MESES) {
            throw new IllegalArgumentException("La duración máxima es de " + MAX_MESES + " meses");
        }
        this.meses = meses;
    }
}