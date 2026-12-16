package cl.anzuelodorado.dao;

import cl.anzuelodorado.model.Contratacion;
import cl.anzuelodorado.model.EstadoContratacion;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public interface ContratacionDAO {

    void insertar(Contratacion contrato);

    List<Contratacion> listar();

    Optional<Contratacion> buscarPorId(String id);

    boolean actualizarObservaciones(String id, String texto);

    void conContratacionesBloqueadas(Consumer<List<Contratacion>> accion);

    boolean actualizarEstado(String id,
                             EstadoContratacion anterior,
                             EstadoContratacion nuevo);

    boolean eliminarPendiente(String id);
}