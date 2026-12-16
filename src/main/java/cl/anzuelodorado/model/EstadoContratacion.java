package cl.anzuelodorado.model;

// Estados posibles de una contratación
public enum EstadoContratacion {

    PENDIENTE,     // Espera confirmación
    CONFIRMADO,    // Solicitud aceptada
    EN_EJECUCION,  // Servicio en curso
    FINALIZADO,    // Servicio terminado
    CANCELADO      // Contratación anulada
}