package cl.anzuelodorado.dao;

import cl.anzuelodorado.model.Cliente;
import java.util.List;
import java.util.Optional;

// Define las operaciones disponibles para los clientes.
public interface ClienteDAO {

    void insertar(Cliente cliente);

    Optional<Cliente> buscarPorCodigo(String codigo);

    List<Cliente> listar();

    boolean actualizarNombre(String codigo, String nombre);

    boolean eliminar(String codigo);
}