package cl.anzuelodorado;

import cl.anzuelodorado.conexion.ConexionBD;
import cl.anzuelodorado.controller.PrincipalController;
import cl.anzuelodorado.dao.ClienteDAOImpl;
import cl.anzuelodorado.dao.ContratacionDAOImpl;
import cl.anzuelodorado.repository.ClienteRepository;
import cl.anzuelodorado.repository.ContratacionRepository;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.sql.SQLException;

public class Main extends Application {
    private ConexionBD bd;

    @Override
    public void start(Stage ventana) throws Exception {
        FXMLLoader carga = new FXMLLoader(Main.class.getResource("/principal.fxml"));
        ventana.setScene(new Scene(carga.load()));
        PrincipalController pantalla = carga.getController();

        // Se entrega cada repositorio al controlador solo al conectar.
        pantalla.alConectar((usuario, clave) -> {
            ConexionBD nueva = new ConexionBD(usuario, clave);
            try {
                pantalla.cargar(new ClienteRepository(new ClienteDAOImpl(nueva)),
                        new ContratacionRepository(new ContratacionDAOImpl(nueva)));
            } catch (RuntimeException error) {
                nueva.close();
                throw error;
            }
            ConexionBD anterior = bd;
            bd = nueva;
            if (anterior != null) anterior.close();
        });

        ventana.setTitle("Anzuelo Dorado");
        ventana.setMinWidth(790);
        ventana.setMinHeight(420);
        ventana.show();
    }

    @Override
    public void stop() throws SQLException {
        if (bd != null) bd.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}