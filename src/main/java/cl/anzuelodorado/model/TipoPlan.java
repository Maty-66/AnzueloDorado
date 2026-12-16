package cl.anzuelodorado.model;

// Un enum limita los valores que puede tomar el plan de un cliente.
public enum TipoPlan {

    // Cada opción indica su nombre, precio mensual en pesos y cupos.
    SIN_PLAN("Sin plan", 0, 0),
    BASICA("Básica", 10000, 100),
    PREMIUM("Premium", 20000, 50),
    VIP("VIP", 35000, 20);

    // Estos datos son fijos para cada plan.
    private final String etiqueta;
    private final int precioMensual;
    private final int capacidadMaxima;

    // Java llama a este constructor una vez por cada opción.
    TipoPlan(String etiqueta, int precioMensual, int capacidadMaxima) {
        this.etiqueta = etiqueta;
        this.precioMensual = precioMensual;
        this.capacidadMaxima = capacidadMaxima;
    }

    // Los getters permiten consultar los datos del plan.
    public String getEtiqueta() {
        return etiqueta;
    }

    public int getPrecioMensual() {
        return precioMensual;
    }

    public int getCapacidadMaxima() {
        return capacidadMaxima;
    }

    // SIN_PLAN indica que el cliente aún no ha contratado un plan.
    public boolean esContratable() {
        return this != SIN_PLAN;
    }

    // Al mostrar el plan, usa el texto legible, por ejemplo "Básica".
    @Override
    public String toString() {
        return etiqueta;
    }
}