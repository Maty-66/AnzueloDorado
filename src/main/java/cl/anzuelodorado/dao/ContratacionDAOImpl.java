package cl.anzuelodorado.dao;

import cl.anzuelodorado.conexion.ConexionBD;
import cl.anzuelodorado.model.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public final class ContratacionDAOImpl implements ContratacionDAO {
    private final Connection conexion;

    // Las tres tablas de detalle se unen con su contratación y su cliente.
    private static final String CONSULTA = """
            SELECT c.id, c.codigo_cliente, c.fecha_creacion, c.fecha_confirmacion, c.estado, c.observaciones,
                   c.descuento_aplicado, cli.nombre, cli.fecha_registro,
                   s.codigo_plan, s.meses, b.codigo_bote, b.horas, a.codigo_anzuelo, a.cantidad
            FROM contratacion c
            JOIN cliente cli ON cli.codigo = c.codigo_cliente
            LEFT JOIN suscripcion s ON s.id_contratacion = c.id
            LEFT JOIN arriendo_bote b ON b.id_contratacion = c.id
            LEFT JOIN venta_anzuelo a ON a.id_contratacion = c.id
            """;

    public ContratacionDAOImpl(ConexionBD bd) {
        conexion = bd.obtenerConexion();
    }

    @Override
    public void insertar(Contratacion contrato) {
        if (contrato.getEstado() != EstadoContratacion.PENDIENTE) {
            throw new IllegalArgumentException("La contratación nueva debe estar pendiente.");
        }
        enTransaccion(() -> {
            if (contrato instanceof Suscripcion s) {
                insertarBase(s, s.getTipoPlan().getPrecioMensual(), 0);
                insertarDetalle("INSERT INTO suscripcion (id_contratacion, codigo_plan, meses) VALUES (?, ?, ?)",
                        s.getId(), s.getTipoPlan().name(), s.getMeses());
            } else if (contrato instanceof ArriendoBote b) {
                insertarBase(b, b.getTipoBote().getPrecioPorHora(), b.getDescuentoAplicado());
                insertarDetalle("INSERT INTO arriendo_bote (id_contratacion, codigo_bote, horas) VALUES (?, ?, ?)",
                        b.getId(), b.getTipoBote().name(), b.getHoras());
            } else if (contrato instanceof VentaAnzuelo a) {
                insertarBase(a, a.getTipoAnzuelo().getPrecioUnitario(), a.getDescuentoAplicado());
                insertarDetalle("INSERT INTO venta_anzuelo (id_contratacion, codigo_anzuelo, cantidad) VALUES (?, ?, ?)",
                        a.getId(), a.getTipoAnzuelo().name(), a.getCantidad());
            } else {
                throw new IllegalArgumentException("Servicio desconocido.");
            }
            return true;
        });
    }

    private void insertarBase(Contratacion c, int tarifa, double descuento) throws SQLException {
        String sql = """
                INSERT INTO contratacion
                (id, codigo_cliente, fecha_creacion, tarifa_pactada, descuento_aplicado, observaciones)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, c.getId());
            ps.setString(2, c.getCliente().getCodigo());
            ps.setObject(3, c.getFechaCreacion());
            ps.setInt(4, tarifa);
            ps.setDouble(5, descuento);
            ps.setString(6, c.getObservaciones());
            if (ps.executeUpdate() != 1) throw new SQLException("No se guardó la contratación.");
        }
    }

    private void insertarDetalle(String sql, String id, String tipo, int unidades) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, id);
            ps.setString(2, tipo);
            ps.setInt(3, unidades);
            if (ps.executeUpdate() != 1) throw new SQLException("No se guardó el detalle.");
        }
    }

    private List<Contratacion> leerLista(String sql) throws SQLException {
        List<Contratacion> lista = new ArrayList<>();
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(leer(rs));
        }
        return lista;
    }

    @Override
    public List<Contratacion> listar() {
        try {
            return leerLista(CONSULTA + " ORDER BY c.fecha_creacion DESC, c.id");
        } catch (SQLException e) {
            throw new PersistenciaException("Error al listar las contrataciones.", e);
        }
    }

    // Para este club pequeño se leen y bloquean las contrataciones en una sola operación.
    // El repositorio valida y guarda antes de que se libere el bloqueo.
    @Override
    public void conContratacionesBloqueadas(Consumer<List<Contratacion>> accion) {
        enTransaccion(() -> {
            List<Contratacion> filas = leerLista(CONSULTA + " ORDER BY c.id FOR UPDATE");
            accion.accept(filas);
            return true;
        });
    }

    @Override
    public Optional<Contratacion> buscarPorId(String id) {
        try (PreparedStatement ps = conexion.prepareStatement(CONSULTA + " WHERE c.id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar la contratación.", e);
        }
    }

    private Contratacion leer(ResultSet rs) throws SQLException {
        Cliente cliente = new Cliente(rs.getString("codigo_cliente"), rs.getString("nombre"),
                rs.getObject("fecha_registro", LocalDate.class));
        String id = rs.getString("id");
        LocalDate fecha = rs.getObject("fecha_creacion", LocalDate.class);
        EstadoContratacion estado = EstadoContratacion.valueOf(rs.getString("estado"));
        String notas = rs.getString("observaciones");
        double descuento = rs.getDouble("descuento_aplicado");

        if (rs.getString("codigo_plan") != null) {
            return new Suscripcion(id, cliente, fecha, estado, notas,
                    TipoPlan.valueOf(rs.getString("codigo_plan")), rs.getInt("meses"),
                    rs.getObject("fecha_confirmacion", LocalDate.class));
        }
        if (rs.getString("codigo_bote") != null) {
            return new ArriendoBote(id, cliente, fecha, estado, notas,
                    TipoBote.valueOf(rs.getString("codigo_bote")), rs.getInt("horas"), descuento);
        }
        if (rs.getString("codigo_anzuelo") != null) {
            return new VentaAnzuelo(id, cliente, fecha, estado, notas,
                    TipoAnzuelo.valueOf(rs.getString("codigo_anzuelo")), rs.getInt("cantidad"), descuento);
        }
        throw new SQLException("Contratación sin detalle " + id);
    }

    @Override
    public boolean actualizarObservaciones(String id, String texto) {
        String sql = "UPDATE contratacion SET observaciones = ? WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, texto);
            ps.setString(2, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al editar las observaciones.", e);
        }
    }

    @Override
    public boolean actualizarEstado(String id, EstadoContratacion anterior, EstadoContratacion nuevo) {
        String sql = """
                UPDATE contratacion
                SET estado = ?, fecha_confirmacion =
                    CASE WHEN ? = 'CONFIRMADO' THEN CURRENT_DATE ELSE fecha_confirmacion END
                WHERE id = ? AND estado = ?
                """;
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, nuevo.name());
            ps.setString(2, nuevo.name());
            ps.setString(3, id);
            ps.setString(4, anterior.name());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al guardar el estado.", e);
        }
    }

    @Override
    public boolean eliminarPendiente(String id) {
        return enTransaccion(() -> {
            String consulta = "SELECT estado FROM contratacion WHERE id = ? FOR UPDATE";
            try (PreparedStatement ps = conexion.prepareStatement(consulta)) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || !"PENDIENTE".equals(rs.getString("estado"))) return false;
                }
            }
            String detalle = switch (id.substring(3, 6)) {
                case "SUS" -> "DELETE FROM suscripcion WHERE id_contratacion = ?";
                case "BOT" -> "DELETE FROM arriendo_bote WHERE id_contratacion = ?";
                case "ANZ" -> "DELETE FROM venta_anzuelo WHERE id_contratacion = ?";
                default -> throw new SQLException("Tipo de contratación inválido.");
            };
            borrarFila(detalle, id);
            borrarFila("DELETE FROM contratacion WHERE id = ? AND estado = 'PENDIENTE'", id);
            return true;
        });
    }

    private void borrarFila(String sql, String id) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, id);
            if (ps.executeUpdate() != 1) throw new SQLException("No se encontró la fila que se iba a eliminar.");
        }
    }

    @FunctionalInterface
    private interface Operacion {
        boolean ejecutar() throws SQLException;
    }

    // La contratación y su detalle se guardan o se eliminan juntos.
    // Si ya existe una transacción, su dueño conserva el control del commit.
    private boolean enTransaccion(Operacion operacion) {
        try {
            boolean propia = conexion.getAutoCommit();
            Savepoint inicio = null;
            if (propia) conexion.setAutoCommit(false);
            else inicio = conexion.setSavepoint();
            try {
                boolean resultado = operacion.ejecutar();
                if (propia) conexion.commit();
                else conexion.releaseSavepoint(inicio);
                return resultado;
            } catch (SQLException | RuntimeException error) {
                try {
                    if (propia) conexion.rollback();
                    else conexion.rollback(inicio);
                } catch (SQLException fallo) {
                    error.addSuppressed(fallo);
                    if (propia) conexion.close();
                }
                throw error;
            } finally {
                if (propia && !conexion.isClosed()) conexion.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo completar la operación en MySQL.", e);
        }
    }
}