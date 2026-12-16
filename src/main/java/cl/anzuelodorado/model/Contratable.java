package cl.anzuelodorado.model;

// Define las operaciones comunes de los servicios del club
public interface Contratable {

    // Devuelve el precio total del servicio
    double calcularPrecioTotal();

    // Comprueba si quedan cupos disponibles
    boolean verificarDisponibilidad(int enUsoActual);

    // Permite actualizar el estado de la contratación
    void actualizarEstado(EstadoContratacion nuevoEstado);
}