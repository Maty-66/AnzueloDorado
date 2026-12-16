package cl.anzuelodorado.model;

// Cada tipo tiene un nombre, un precio por unidad en pesos y un inventario inicial.
public enum TipoAnzuelo {
    SIMPLE("Simple", 500, 500),
    DOBLE("Doble", 800, 300),
    TRIPLE("Triple", 1200, 200);

    private final String etiqueta;
    private final int precioUnitario;
    private final int inventarioMaximo;

    TipoAnzuelo(String etiqueta, int precioUnitario, int inventarioMaximo) {
        this.etiqueta = etiqueta;
        this.precioUnitario = precioUnitario;
        this.inventarioMaximo = inventarioMaximo;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public int getPrecioUnitario() {
        return precioUnitario;
    }

    // Para calcular lo que queda, se restan las unidades ya vendidas de este tipo.
    public int getInventarioMaximo() {
        return inventarioMaximo;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}