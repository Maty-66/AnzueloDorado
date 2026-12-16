package cl.anzuelodorado.model;

import java.time.LocalDate; // Representa una fecha sin hora
import java.util.ArrayList; // Permite agregar compras a la lista
import java.util.List; // Define el tipo de la lista

public class Cliente {

    // El límite es el mismo para todos los clientes.
    public static final int MAX_ARRIENDOS_ACTIVOS = 2;

    // ATRIBUTOS
    private final String codigo; // Se asigna una sola vez
    private String nombre; // Se puede modificar

    private final LocalDate fechaRegistro; // Día en que se registra el cliente
    private TipoPlan plan; // Plan elegido por el cliente
    private LocalDate vigenciaSuscripcion; // Último día de validez del plan

    private int arriendosActivos; // Cantidad de botes que aún no devuelve
    private final List<String> historialCompras; // Códigos de sus compras

    // CONSTRUCTOR
    public Cliente(String codigo, String nombre) {
        this(codigo, nombre, LocalDate.now());
    }

    // Permite recuperar clientes registrados anteriormente.
    public Cliente(String codigo, String nombre, LocalDate fechaRegistro) {

        if (fechaRegistro == null) {
            throw new IllegalArgumentException("Falta la fecha de registro");
        }

        // Comprueba que exista un código
        if (codigo == null) {
            throw new IllegalArgumentException("El código es obligatorio");
        }

        // Comprueba el formato del código
        if (!codigo.matches("CLI-[0-9]{4}")) {
            throw new IllegalArgumentException("El código debe tener el formato CLI-0001");
        }

        this.codigo = codigo; // Guarda el código
        this.nombre = validarNombre(nombre); // Usa la misma validación que el setter

        this.fechaRegistro = fechaRegistro; // Fecha de hoy
        this.plan = TipoPlan.SIN_PLAN; // Empieza sin una suscripción
        this.vigenciaSuscripcion = null; // Todavía no hay fecha de vencimiento
        this.arriendosActivos = 0; // Empieza sin botes arrendados
        this.historialCompras = new ArrayList<>(); // Cada cliente tiene su propia lista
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

    public int getArriendosActivos() {
        return arriendosActivos;
    }

    public List<String> getHistorialCompras() {
        // Se puede consultar la lista sin modificar el historial del cliente.
        return List.copyOf(historialCompras);
    }

    // SETTER
    public void setNombre(String nombre) {
        this.nombre = validarNombre(nombre);
    }

    // El constructor y el setter comparten esta regla.
    private static String validarNombre(String nombre) {

        // Comprueba que el nombre no sea nulo
        if (nombre == null) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }

        // Comprueba que el nombre no esté vacío
        if (nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }

        // Elimina los espacios de los extremos
        return nombre.strip();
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

    // ARRIENDOS
    public boolean puedeArrendar() {
        return arriendosActivos < MAX_ARRIENDOS_ACTIVOS;
    }

    public void incrementarArriendosActivos() {
        // Primero se comprueba el límite. Si ya tiene dos, el contador no cambia.
        if (!puedeArrendar()) {
            throw new IllegalStateException("El cliente ya tiene dos arriendos activos");
        }

        arriendosActivos++; // Se entrega un bote al cliente
    }

    public void decrementarArriendosActivos() {
        // Al devolver un bote, evitamos que el contador quede bajo cero.
        if (arriendosActivos > 0) {
            arriendosActivos--;
        }
    }

    // COMPRAS
    public void registrarCompra(String idCompra) {
        if (idCompra == null) {
            throw new IllegalArgumentException("Falta el código de la compra");
        }

        if (idCompra.isBlank()) {
            throw new IllegalArgumentException("El código de compra no puede estar vacío");
        }

        historialCompras.add(idCompra.strip()); // Guarda el código sin espacios externos
    }

    // DESCUENTOS
    public double obtenerDescuento(String tipoServicio) {
        // Un plan vencido o cancelado no entrega descuentos.
        if (!tieneSuscripcionActiva()) {
            return 0.0;
        }

        if (tipoServicio == null) {
            return 0.0;
        }

        // Aceptamos "bote" y "anzuelo" sin distinguir mayúsculas ni espacios externos.
        String servicio = tipoServicio.strip();

        // El resultado es una fracción del precio. Por ejemplo, 0.15 significa 15 %.
        if (servicio.equalsIgnoreCase("bote")) {
            if (plan == TipoPlan.BASICA) return 0.05;
            if (plan == TipoPlan.PREMIUM) return 0.15;
            if (plan == TipoPlan.VIP) return 0.25;
        }

        if (servicio.equalsIgnoreCase("anzuelo")) {
            if (plan == TipoPlan.BASICA) return 0.05;
            if (plan == TipoPlan.PREMIUM) return 0.10;
            if (plan == TipoPlan.VIP) return 0.20;
        }

        return 0.0; // Los demás servicios no tienen descuento
    }
}