package cl.anzuelodorado.dao;

// Permite gestionar los errores de la base de datos.
public class PersistenciaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}