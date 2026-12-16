package cl.anzuelodorado;

import cl.anzuelodorado.conexion.ConexionBD;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;

// Ejecuta este main en IntelliJ. La prueba solo lee el catálogo de planes.
public class PruebaConexion {
    public static void main(String[] args) throws SQLException {
        JTextField usuario = new JTextField("root");
        JPasswordField clave = new JPasswordField(20);
        Object[] campos = {"Usuario de MySQL", usuario, "Contraseña de MySQL", clave};

        int opcion = JOptionPane.showConfirmDialog(null, campos,
                "Anzuelo Dorado · MySQL local", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (opcion != JOptionPane.OK_OPTION) {
            System.out.println("Prueba cancelada.");
            return;
        }

        char[] datos = clave.getPassword();
        clave.setText("");
        try {
            probar(usuario.getText(), new String(datos));
        } finally {
            Arrays.fill(datos, '\0');
        }
    }

    static void probar(String usuario, String clave) throws SQLException {
        // El signo ? recibe el código del plan como parámetro.
        String sql = "SELECT DATABASE() AS base_actual, precio_mensual "
                + "FROM tipo_plan WHERE codigo = ?";

        try (ConexionBD bd = new ConexionBD(usuario, clave);
             PreparedStatement consulta = bd.obtenerConexion().prepareStatement(sql)) {
            consulta.setString(1, "PREMIUM");

            try (ResultSet filas = consulta.executeQuery()) {
                if (!filas.next()) {
                    throw new IllegalStateException("No se encontró PREMIUM en tipo_plan.");
                }
                System.out.println("Base de datos: " + filas.getString("base_actual"));
                int precio = filas.getInt("precio_mensual");
                System.out.println("Plan Premium mensual: $" + precio);
                if (precio != 20000) {
                    throw new IllegalStateException("Revisa la tarifa de práctica del plan Premium.");
                }
            }
        }
        System.out.println("Prueba de conexión correcta.");
    }
}
