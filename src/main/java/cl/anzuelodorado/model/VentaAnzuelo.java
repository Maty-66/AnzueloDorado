package cl.anzuelodorado.model;

import java.time.LocalDate;

// La venta hereda de Contratacion el cliente, la fecha, el estado y las observaciones.
public final class VentaAnzuelo extends Contratacion {

    public static final int MIN_CANTIDAD = 1;
    public static final int MAX_CANTIDAD = 50; // Límite por compra, independiente del inventario.

    private TipoAnzuelo tipoAnzuelo;
    private int cantidad;
    private final double descuentoAplicado;

    // Venta nueva. Se conserva el descuento vigente aunque el cliente cambie de plan.
    public VentaAnzuelo(String id, Cliente cliente, TipoAnzuelo tipoAnzuelo,
                        int cantidad, String observaciones) {
        super(id, cliente, observaciones);
        setTipoAnzuelo(tipoAnzuelo);
        setCantidad(cantidad);
        this.descuentoAplicado = cliente.obtenerDescuento("anzuelo");
    }

    // Al recuperar una venta guardada, se usan su fecha, estado y descuento originales.
    public VentaAnzuelo(String id, Cliente cliente, LocalDate fechaCreacion,
                        EstadoContratacion estado, String observaciones,
                        TipoAnzuelo tipoAnzuelo, int cantidad, double descuentoAplicado) {
        super(id, cliente, fechaCreacion, estado, observaciones);
        setTipoAnzuelo(tipoAnzuelo);
        setCantidad(cantidad);

        // El descuento se guarda como fracción. Por ejemplo, 0.10 equivale al 10 %.
        if (!(descuentoAplicado >= 0.0 && descuentoAplicado <= 1.0)) {
            throw new IllegalArgumentException("El descuento debe estar entre 0 y 1");
        }
        this.descuentoAplicado = descuentoAplicado;
    }

    @Override
    public String getTipoServicio() {
        return "Venta de anzuelos";
    }

    @Override
    public String getDetalle() {
        String unidad = (cantidad == 1) ? " unidad" : " unidades";
        String detalle = tipoAnzuelo.getEtiqueta() + " (" + cantidad + unidad;
        if (descuentoAplicado > 0) {
            long porcentaje = Math.round(descuentoAplicado * 100);
            detalle += ", " + porcentaje + "% de descuento";
        }
        return detalle + ")";
    }

    public double calcularSubtotal() {
        return (double) tipoAnzuelo.getPrecioUnitario() * cantidad;
    }

    // Aplicamos el descuento al subtotal y redondeamos al peso más cercano.
    @Override
    public double calcularPrecioTotal() {
        return Math.round(calcularSubtotal() * (1.0 - descuentoAplicado));
    }

    // Se cuentan las unidades de otras ventas del mismo tipo, excluyendo las canceladas.
    @Override
    public boolean verificarDisponibilidad(int unidadesVendidas) {
        if (unidadesVendidas < 0) {
            return false;
        }
        int disponibles = tipoAnzuelo.getInventarioMaximo() - unidadesVendidas;
        return cantidad <= disponibles;
    }

    public TipoAnzuelo getTipoAnzuelo() {
        return tipoAnzuelo;
    }

    public void setTipoAnzuelo(TipoAnzuelo tipoAnzuelo) {
        if (tipoAnzuelo == null) {
            throw new IllegalArgumentException("Debes elegir un tipo de anzuelo");
        }
        // Al cambiar el tipo, la cantidad anterior debe caber en el nuevo inventario.
        if (cantidad > tipoAnzuelo.getInventarioMaximo()) {
            throw new IllegalArgumentException("La cantidad supera el inventario del nuevo tipo");
        }
        this.tipoAnzuelo = tipoAnzuelo;
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        if (cantidad < MIN_CANTIDAD) {
            throw new IllegalArgumentException("La venta debe incluir al menos un anzuelo");
        }
        if (cantidad > MAX_CANTIDAD) {
            throw new IllegalArgumentException("Cada compra admite hasta " + MAX_CANTIDAD + " anzuelos");
        }
        if (cantidad > tipoAnzuelo.getInventarioMaximo()) {
            throw new IllegalArgumentException("La cantidad supera el inventario máximo de "
                    + tipoAnzuelo.getInventarioMaximo() + " unidades");
        }
        this.cantidad = cantidad;
    }

    public double getDescuentoAplicado() {
        return descuentoAplicado;
    }
}