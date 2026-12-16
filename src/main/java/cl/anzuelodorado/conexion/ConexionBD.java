package cl.anzuelodorado.conexion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// Cada operación abre su propia conexión a la base de práctica.
public final class ConexionBD implements AutoCloseable {
    private static final String URL =
            "jdbc:mysql://127.0.0.1:3306/anzuelo_dorado_practica"
            + "?connectTimeout=5000&socketTimeout=15000";

    private final Connection conexion;

    // La contraseña se recibe al conectar y no se guarda en el código.
    public ConexionBD(String usuario, String clave) throws SQLException {
        if (usuario == null || usuario.isBlank() || clave == null || clave.isEmpty()) {
            throw new IllegalArgumentException("Falta el usuario o la contraseña de MySQL.");
        }
        conexion = DriverManager.getConnection(URL, usuario.strip(), clave);
    }

    // Permite preparar consultas usando la misma conexión.
    public Connection obtenerConexion() {
        return conexion;
    }

    // El bloque try con recursos llama a close() incluso si la consulta falla.
    @Override
    public void close() throws SQLException {
        conexion.close();
    }
}
