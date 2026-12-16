package cl.anzuelodorado.dao;

import cl.anzuelodorado.conexion.ConexionBD;
import cl.anzuelodorado.model.Cliente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ClienteDAOImpl implements ClienteDAO {

    private final Connection conexion;

    public ClienteDAOImpl(ConexionBD bd) {
        this.conexion = bd.obtenerConexion();
    }

    // Registrar un cliente.
    @Override
    public void insertar(Cliente cliente) {

        String sql = "INSERT INTO cliente "
                + "(codigo, nombre, fecha_registro) VALUES (?, ?, ?)";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setString(1, cliente.getCodigo());
            ps.setString(2, cliente.getNombre());
            ps.setObject(3, cliente.getFechaRegistro());

            if (ps.executeUpdate() != 1) {
                throw new SQLException("No se registró el cliente");
            }

        } catch (SQLException e) {

            if (e.getErrorCode() == 1062) {
                throw new PersistenciaException(
                        "El código de cliente ya existe", e);
            }

            throw new PersistenciaException(
                    "Error al registrar cliente", e);
        }
    }

    // Buscar un cliente mediante su código.
    @Override
    public Optional<Cliente> buscarPorCodigo(String codigo) {

        String sql = "SELECT codigo, nombre, fecha_registro "
                + "FROM cliente WHERE codigo = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setString(1, codigo);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return Optional.of(leerCliente(rs));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {

            throw new PersistenciaException(
                    "Error al buscar cliente", e);
        }
    }

    // Obtener todos los clientes registrados.
    @Override
    public List<Cliente> listar() {

        List<Cliente> clientes = new ArrayList<>();

        String sql = "SELECT codigo, nombre, fecha_registro "
                + "FROM cliente ORDER BY codigo";

        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                clientes.add(leerCliente(rs));
            }

            return clientes;

        } catch (SQLException e) {

            throw new PersistenciaException(
                    "Error al listar clientes", e);
        }
    }

    // Modificar el nombre de un cliente.
    @Override
    public boolean actualizarNombre(String codigo, String nombre) {

        String sql = "UPDATE cliente SET nombre = ? WHERE codigo = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setString(1, nombre);
            ps.setString(2, codigo);

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {

            throw new PersistenciaException(
                    "Error al actualizar cliente", e);
        }
    }

    // Eliminar un cliente.
    @Override
    public boolean eliminar(String codigo) {

        String sql = "DELETE FROM cliente WHERE codigo = ?";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setString(1, codigo);

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {

            if (e.getErrorCode() == 1451) {
                throw new PersistenciaException(
                        "El cliente tiene contrataciones asociadas", e);
            }

            throw new PersistenciaException(
                    "Error al eliminar cliente", e);
        }
    }

    // Convierte una fila de MySQL en un objeto Cliente.
    private Cliente leerCliente(ResultSet rs) throws SQLException {

        return new Cliente(
                rs.getString("codigo"),
                rs.getString("nombre"),
                rs.getObject("fecha_registro", LocalDate.class)
        );
    }
}