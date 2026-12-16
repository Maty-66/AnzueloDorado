package cl.anzuelodorado.model;

// Cada opción indica el nombre, el precio por hora en pesos y la cantidad de botes.
public enum TipoBote {
    KAYAK("Kayak", 5000, 10),
    REMO("Bote a remo", 8000, 8),
    MOTOR("Bote a motor", 15000, 5);

    private final String etiqueta;
    private final int precioPorHora;
    private final int capacidadMaxima;

    TipoBote(String etiqueta, int precioPorHora, int capacidadMaxima) {
        this.etiqueta = etiqueta;
        this.precioPorHora = precioPorHora;
        this.capacidadMaxima = capacidadMaxima;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public int getPrecioPorHora() {
        return precioPorHora;
    }

    // Es la cantidad total de botes de este tipo que tiene el club.
    public int getCapacidadMaxima() {
        return capacidadMaxima;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
