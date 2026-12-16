package cl.anzuelodorado.repository;

import cl.anzuelodorado.dao.ClienteDAO;
import cl.anzuelodorado.model.Cliente;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class ClienteRepository {

    private final ClienteDAO dao;

    public ClienteRepository(ClienteDAO dao) {
        this.dao = dao;
    }

    // Registrar cliente.
    public Cliente registrar(String codigo, String nombre) {

        Cliente cliente = new Cliente(normalizar(codigo), nombre);

        dao.insertar(cliente);

        return cliente;
    }

    // Buscar cliente.
    public Optional<Cliente> buscarPorCodigo(String codigo) {
        return dao.buscarPorCodigo(normalizar(codigo));
    }

    // Listar clientes.
    public List<Cliente> listar() {
        return dao.listar();
    }

    // Actualizar cliente.
    public void actualizarNombre(String codigo, String nombre) {

        Cliente cliente = buscarPorCodigo(codigo)
                .orElseThrow(() ->
                        new IllegalArgumentException("Cliente inexistente"));

        cliente.setNombre(nombre);

        if (!dao.actualizarNombre(cliente.getCodigo(),
                cliente.getNombre())) {

            throw new IllegalStateException(
                    "No se pudo actualizar el cliente");
        }
    }

    // Eliminar cliente.
    public void eliminar(String codigo) {

        if (!dao.eliminar(normalizar(codigo))) {
            throw new IllegalArgumentException(
                    "El cliente no existe");
        }
    }

    // Normalizar el código ingresado.
    private String normalizar(String codigo) {

        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException(
                    "Debes ingresar un código");
        }

        return codigo.strip().toUpperCase(Locale.ROOT);
    }
}