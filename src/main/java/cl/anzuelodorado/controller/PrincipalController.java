package cl.anzuelodorado.controller;

import cl.anzuelodorado.model.*;
import cl.anzuelodorado.repository.ClienteRepository;
import cl.anzuelodorado.repository.ContratacionRepository;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Stream;

public class PrincipalController {
    @FXML private Button cambiar;
    @FXML private TabPane pestanas;
    @FXML private TextField buscar;
    @FXML private Button nuevo, editar, eliminar, conectar, recargar;
    @FXML private Label mensaje, estado;
    @FXML private TableView<Cliente> clientes;
    @FXML private TableColumn<Cliente, String> codigo, nombre, fecha;
    @FXML private TableView<Contratacion> contratos;
    @FXML private TableColumn<Contratacion, String> id, socio, detalle, total, situacion, notas;

    private ClienteRepository socios;
    private ContratacionRepository servicios;
    private List<Cliente> listaClientes = List.of();
    private List<Contratacion> listaContratos = List.of();

    @FXML
    private void initialize() {
        DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        NumberFormat pesos = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL"));
        columna(codigo, Cliente::getCodigo);
        columna(nombre, Cliente::getNombre);
        columna(fecha, c -> formato.format(c.getFechaRegistro()));
        columna(id, Contratacion::getId);
        columna(socio, c -> c.getCliente().getNombre());
        columna(detalle, Contratacion::getDetalle);
        columna(total, c -> "$" + pesos.format(c.calcularPrecioTotal()));
        columna(situacion, c -> c.getEstado().name().replace('_', ' '));
        columna(notas, Contratacion::getObservaciones);

        clientes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        contratos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        buscar.textProperty().addListener((o, antes, texto) -> filtrar());
        clientes.getSelectionModel().selectedItemProperty().addListener(o -> botones());
        contratos.getSelectionModel().selectedItemProperty().addListener(o -> botones());
        pestanas.getSelectionModel().selectedIndexProperty().addListener(o -> {
            buscar.clear();
            buscar.setPromptText(enClientes() ? "Buscar por código o nombre" : "Buscar por cliente, servicio o estado");
            botones();
        });
        botones();
    }

    private <T> void columna(TableColumn<T, String> columna, Function<T, String> valor) {
        columna.setCellValueFactory(fila -> new ReadOnlyStringWrapper(valor.apply(fila.getValue())));
    }

    // Main crea la conexión y los repositorios. La pantalla nunca ejecuta SQL.
    @FunctionalInterface
    public interface Acceso {
        void conectar(String usuario, String clave) throws SQLException;
    }

    public void alConectar(Acceso acceso) {
        conectar.setOnAction(evento -> {
            TextField usuario = new TextField("root");
            PasswordField clave = new PasswordField();
            GridPane campos = formulario("Usuario", usuario, "Contraseña", clave);
            if (!aceptar("Conectar a MySQL local", campos)) return;
            try {
                acceso.conectar(usuario.getText(), clave.getText());
            } catch (SQLException e) {
                String aviso = switch (e.getErrorCode()) {
                    case 1045 -> "Revisa el usuario y la contraseña de MySQL.";
                    case 1049 -> "Primero crea la base anzuelo_dorado_practica en Workbench.";
                    default -> "Revisa que MySQL esté iniciado en el puerto 3306 y que Maven haya cargado el conector.";
                };
                avisar(aviso);
            } catch (RuntimeException e) {
                avisar(e.getMessage());
            } finally {
                clave.clear();
            }
        });
    }

    public void cargar(ClienteRepository clientesRepo, ContratacionRepository contratosRepo) {
        List<Cliente> personas = clientesRepo.listar();
        List<Contratacion> solicitudes = contratosRepo.listar();
        socios = clientesRepo;
        servicios = contratosRepo;
        listaClientes = personas;
        listaContratos = solicitudes;
        estado.setText("MySQL local");
        conectar.setText("Reconectar");
        recargar.setDisable(false);
        filtrar();
        mensaje.setText(personas.size() + " clientes  ·  " + solicitudes.size() + " contrataciones");
    }

    @FXML private void actualizar() {
        try {
            cargar(socios, servicios);
        } catch (RuntimeException e) {
            avisar(e.getMessage() + " Puedes volver a conectar.");
        }
    }

    private boolean enClientes() {
        return pestanas.getSelectionModel().getSelectedIndex() == 0;
    }

    private void botones() {
        Contratacion c = contratos.getSelectionModel().getSelectedItem();
        cambiar.setVisible(!enClientes());
        cambiar.setManaged(!enClientes());
        cambiar.setDisable(servicios == null || c == null || !c.estaActiva());
        boolean sinFila = enClientes() ? clientes.getSelectionModel().isEmpty() : c == null;
        nuevo.setText(enClientes() ? "Nuevo cliente" : "Nueva solicitud");
        nuevo.setDisable(socios == null || (!enClientes() && listaClientes.isEmpty()));
        editar.setText(enClientes() ? "Editar" : "Editar notas");
        editar.setDisable(sinFila);
        eliminar.setDisable(sinFila || (!enClientes() && c != null
                && c.getEstado() != EstadoContratacion.PENDIENTE));
    }

    private void filtrar() {
        if (socios == null) return;
        String texto = buscar.getText().strip().toLowerCase(Locale.ROOT);
        clientes.getItems().setAll(listaClientes.stream().filter(c ->
                (c.getCodigo() + " " + c.getNombre()).toLowerCase(Locale.ROOT).contains(texto)).toList());
        contratos.getItems().setAll(listaContratos.stream().filter(c ->
                (c.getId() + " " + c.getCliente().getNombre() + " " + c.getCliente().getCodigo()
                        + " " + c.getTipoServicio() + " " + c.getDetalle() + " " + c.getObservaciones()
                        + " " + c.getEstado().name().replace('_', ' ')).toLowerCase(Locale.ROOT).contains(texto)).toList());
        clientes.setPlaceholder(new Label(texto.isEmpty() ? "Agrega tu primer cliente." : "Sin coincidencias."));
        contratos.setPlaceholder(new Label(listaClientes.isEmpty() ? "Primero registra un cliente."
                : texto.isEmpty() ? "Aún no hay solicitudes." : "Sin coincidencias."));
        clientes.sort();
        contratos.sort();
        botones();
    }

    @FXML private void agregar() {
        try {
            if (enClientes()) {
                String codigoNuevo = siguiente("CLI-", listaClientes.stream().map(Cliente::getCodigo));
                TextField campo = new TextField();
                if (!aceptar("Nuevo cliente · " + codigoNuevo, formulario("Nombre", campo))) return;
                socios.registrar(codigoNuevo, validarNombre(campo));
            } else {
                if (!nuevaSolicitud()) return;
            }
            buscar.clear();
            actualizar();
        } catch (RuntimeException e) {
            avisar(e.getMessage());
        }
    }

    private boolean nuevaSolicitud() {
        ComboBox<String> persona = new ComboBox<>();
        for (Cliente c : listaClientes) persona.getItems().add(c.getNombre() + " · " + c.getCodigo());
        persona.setPromptText("Selecciona un cliente");
        ComboBox<String> servicio = new ComboBox<>();
        servicio.getItems().addAll("Suscripción", "Arriendo de bote", "Venta de anzuelos");
        ComboBox<Object> tipo = new ComboBox<>();
        ComboBox<Integer> unidades = new ComboBox<>();
        Label unidad = new Label();
        TextField nota = new TextField();
        servicio.valueProperty().addListener((o, antes, valor) -> {
            int opcion = servicio.getItems().indexOf(valor);
            if (opcion == 0) {
                tipo.getItems().setAll(TipoPlan.BASICA, TipoPlan.PREMIUM, TipoPlan.VIP);
                unidad.setText("Meses");
            } else if (opcion == 1) {
                tipo.getItems().setAll(Arrays.asList(TipoBote.values()));
                unidad.setText("Horas");
            } else {
                tipo.getItems().setAll(Arrays.asList(TipoAnzuelo.values()));
                unidad.setText("Cantidad");
            }
            int max = opcion == 0 ? Suscripcion.MAX_MESES :
                    opcion == 1 ? ArriendoBote.MAX_HORAS : VentaAnzuelo.MAX_CANTIDAD;
            unidades.getItems().clear();
            for (int i = 1; i <= max; i++) unidades.getItems().add(i);
            tipo.getSelectionModel().selectFirst();
            unidades.getSelectionModel().selectFirst();
        });
        servicio.getSelectionModel().selectFirst();
        GridPane campos = formulario("Cliente", persona, "Servicio", servicio, "Tipo", tipo);
        campos.addRow(3, unidad, unidades);
        campos.addRow(4, new Label("Notas"), nota);
        if (!aceptar("Nueva solicitud", campos)) return false;
        int indice = persona.getSelectionModel().getSelectedIndex();
        if (indice < 0) throw new IllegalArgumentException("Selecciona un cliente.");
        Cliente cliente = paraCotizar(listaClientes.get(indice));
        String texto = nota.getText().strip();
        int cantidad = unidades.getValue();
        Stream<String> ids = listaContratos.stream().map(Contratacion::getId);
        Contratacion solicitud = switch (tipo.getValue()) {
            case TipoPlan plan -> new Suscripcion(siguiente("AD-SUS-", ids), cliente, plan, cantidad, texto);
            case TipoBote bote -> new ArriendoBote(siguiente("AD-BOT-", ids), cliente, bote, cantidad, texto);
            case TipoAnzuelo anzuelo -> new VentaAnzuelo(siguiente("AD-ANZ-", ids), cliente, anzuelo, cantidad, texto);
            default -> throw new IllegalArgumentException("Selecciona un tipo de servicio.");
        };
        servicios.registrar(solicitud);
        return true;
    }

    // La tabla cliente no tiene una columna para el plan. Para cotizar usamos
    // la vigencia del modelo Suscripcion y una copia temporal que no se guarda.
    private Cliente paraCotizar(Cliente elegido) {
        Cliente copia = new Cliente(elegido.getCodigo(), elegido.getNombre(), elegido.getFechaRegistro());
        LocalDate hoy = LocalDate.now();
        for (Contratacion c : servicios.listar()) {
            if (c instanceof Suscripcion s && s.getCliente().getCodigo().equals(elegido.getCodigo())
                    && s.vigenteEn(hoy)) {
                copia.registrarSuscripcion(s.getTipoPlan(), s.getMeses());
                break;
            }
        }
        return copia;
    }

    @FXML private void cambiarEstado() {
        Contratacion c = contratos.getSelectionModel().getSelectedItem();
        if (enClientes() || servicios == null || c == null || !c.estaActiva()) return;

        ComboBox<EstadoContratacion> opciones = new ComboBox<>();
        opciones.getItems().setAll(servicios.estadosPermitidos(c.getEstado()));
        opciones.getSelectionModel().selectFirst();
        if (!aceptar("Cambiar estado · " + c.getId(), formulario("Nuevo estado", opciones))) return;

        try {
            servicios.cambiarEstado(c, opciones.getValue());
            actualizar();
        } catch (RuntimeException e) {
            avisar(e.getMessage());
        }
    }

    @FXML private void editarSeleccion() {
        try {
            if (enClientes()) {
                Cliente cliente = clientes.getSelectionModel().getSelectedItem();
                TextField campo = new TextField(cliente.getNombre());
                if (!aceptar("Editar cliente", formulario("Nombre", campo))) return;
                socios.actualizarNombre(cliente.getCodigo(), validarNombre(campo));
            } else {
                Contratacion c = contratos.getSelectionModel().getSelectedItem();
                TextField campo = new TextField(c.getObservaciones());
                if (!aceptar("Editar " + c.getId(), formulario("Notas", campo))) return;
                servicios.editarObservaciones(c.getId(), campo.getText());
            }
            actualizar();
        } catch (RuntimeException e) {
            avisar(e.getMessage());
        }
    }

    @FXML private void eliminarSeleccion() {
        try {
            Cliente persona = clientes.getSelectionModel().getSelectedItem();
            Contratacion c = contratos.getSelectionModel().getSelectedItem();
            String etiqueta = enClientes() ? persona.getCodigo() + " · " + persona.getNombre() : c.getId();
            if (!aceptar("Confirmar eliminación", new Label("¿Eliminar " + etiqueta + "?"))) return;
            if (enClientes()) socios.eliminar(persona.getCodigo());
            else servicios.eliminar(c.getId());
            actualizar();
        } catch (RuntimeException e) {
            avisar(e.getMessage());
        }
    }

    private String siguiente(String prefijo, Stream<String> codigos) {
        Set<String> usados = new HashSet<>(codigos.toList());
        for (int i = 1; i <= 9999; i++) {
            String codigo = prefijo + String.format(Locale.ROOT, "%04d", i);
            if (!usados.contains(codigo)) return codigo;
        }
        throw new IllegalStateException("No quedan códigos disponibles.");
    }

    private String validarNombre(TextField campo) {
        String texto = campo.getText().strip();
        if (texto.isEmpty() || texto.codePointCount(0, texto.length()) > 120) {
            throw new IllegalArgumentException("Escribe un nombre de 1 a 120 caracteres.");
        }
        return texto;
    }

    private GridPane formulario(Object... pares) {
        GridPane campos = new GridPane();
        campos.setHgap(12);
        campos.setVgap(10);
        for (int i = 0; i < pares.length; i += 2) {
            Control campo = (Control) pares[i + 1];
            campo.setPrefWidth(260);
            campos.addRow(i / 2, new Label((String) pares[i]), campo);
        }
        return campos;
    }

    private boolean aceptar(String titulo, Node contenido) {
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle(titulo);
        dialogo.initOwner(pestanas.getScene().getWindow());
        dialogo.getDialogPane().setContent(contenido);
        ButtonType aceptar = new ButtonType("Aceptar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(aceptar, cancelar);
        return dialogo.showAndWait().orElse(cancelar) == aceptar;
    }

    private void avisar(String texto) {
        Alert alerta = new Alert(Alert.AlertType.WARNING, texto, ButtonType.OK);
        alerta.initOwner(pestanas.getScene().getWindow());
        alerta.setTitle("Anzuelo Dorado");
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }
}