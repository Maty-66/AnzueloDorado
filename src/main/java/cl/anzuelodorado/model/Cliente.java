package cl.anzuelodorado.model;

import java.time.LocalDate; // Representa una fecha sin hora

public class Cliente {

    // ATRIBUTOS
    private final String codigo; // Se asigna una sola vez
    private String nombre; // Se puede modificar

    private final LocalDate fechaRegistro; // Día en que se registra el cliente
    private TipoPlan plan; // Plan elegido por el cliente
    private LocalDate vigenciaSuscripcion; // Último día de validez del plan

    // CONSTRUCTOR
    public Cliente(String codigo, String nombre) {

        // Comprueba que exista un código
        if (codigo == null) {
            throw new IllegalArgumentException("El código es obligatorio");
        }

        // Comprueba el formato del código
        if (!codigo.matches("CLI-[0-9]{4}")) {
            throw new IllegalArgumentException("El código debe tener el formato CLI-0001");
        }

        this.codigo = codigo; // Guarda el código
        setNombre(nombre); // Valida y guarda el nombre

        this.fechaRegistro = LocalDate.now(); // Fecha de hoy
        this.plan = TipoPlan.SIN_PLAN; // Empieza sin una suscripción
        this.vigenciaSuscripcion = null; // Todavía no hay fecha de vencimiento
    }

    // GETTERS
    public String getCodigo() {
        return codigo; // Devuelve el código
    }

    public String getNombre() {
        return nombre; // Devuelve el nombre
    }

    public LocalDate getFechaRegistro() {
        return fechaRegistro;
    }

    public TipoPlan getPlan() {
        return plan;
    }

    public LocalDate getVigenciaSuscripcion() {
        return vigenciaSuscripcion;
    }

    // SETTER
    public void setNombre(String nombre) {

        // Comprueba que el nombre no sea nulo
        if (nombre == null) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }

        // Comprueba que el nombre no esté vacío
        if (nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }

        // Elimina los espacios de los extremos
        this.nombre = nombre.trim();
    }

    // Registra un plan a partir de hoy y calcula cuándo vence.
    public void registrarSuscripcion(TipoPlan nuevoPlan, int meses) {
        if (nuevoPlan == null) {
            throw new IllegalArgumentException("Debes elegir un plan");
        }

        // El enum indica si esta opción se puede contratar.
        if (!nuevoPlan.esContratable()) {
            throw new IllegalArgumentException("Elige Básica, Premium o VIP");
        }

        if (meses < 1) {
            throw new IllegalArgumentException("La duración mínima es de un mes");
        }

        if (meses > 12) {
            throw new IllegalArgumentException("La duración máxima es de 12 meses");
        }

        // Solo cambiamos los datos después de validar el plan y la duración.
        this.plan = nuevoPlan;
        this.vigenciaSuscripcion = LocalDate.now().plusMonths(meses);
    }

    // La suscripción sigue activa durante el día de vencimiento.
    public boolean tieneSuscripcionActiva() {
        if (vigenciaSuscripcion == null) {
            return false;
        }

        return !vigenciaSuscripcion.isBefore(LocalDate.now());
    }

    // Al cancelar, el cliente vuelve a estar sin plan.
    public void cancelarSuscripcion() {
        this.plan = TipoPlan.SIN_PLAN;
        this.vigenciaSuscripcion = null;
    }
}