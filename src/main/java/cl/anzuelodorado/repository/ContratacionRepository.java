package cl.anzuelodorado.repository;

import cl.anzuelodorado.dao.ContratacionDAO;
import cl.anzuelodorado.service.ClubService;
import cl.anzuelodorado.model.Contratacion;
import cl.anzuelodorado.model.EstadoContratacion;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Objects;

public final class ContratacionRepository {
    private final ContratacionDAO dao;

    public ContratacionRepository(ContratacionDAO dao) {
        this.dao = Objects.requireNonNull(dao);
    }

    public void registrar(Contratacion contrato) {
        if (contrato == null || contrato.getEstado() != EstadoContratacion.PENDIENTE) {
            throw new IllegalArgumentException("Se necesita una solicitud pendiente.");
        }
        validarTexto(contrato.getObservaciones());
        dao.insertar(contrato);
    }

    public List<Contratacion> listar() {
        return dao.listar();
    }

    public Optional<Contratacion> buscarPorId(String id) {
        return dao.buscarPorId(normalizar(id));
    }

    public void editarObservaciones(String id, String texto) {
        String limpio = texto == null ? "" : texto.strip();
        validarTexto(limpio);
        if (!dao.actualizarObservaciones(normalizar(id), limpio)) {
            throw new IllegalArgumentException("No se encontró la contratación.");
        }
    }

    public List<EstadoContratacion> estadosPermitidos(EstadoContratacion estado) {
        return ClubService.estadosPermitidos(estado);
    }

    // La fila de JavaFX conserva su estado hasta que MySQL complete el cambio.
    public void cambiarEstado(Contratacion seleccion, EstadoContratacion destino) {
        if (seleccion == null) throw new IllegalArgumentException("Selecciona una contratación.");
        cambiarEstado(seleccion.getId(), seleccion.getEstado(), destino);
    }

    // Se conserva el método anterior para los usos que ya modificaban una copia.
    public void guardarEstado(Contratacion contrato, EstadoContratacion anterior) {
        Objects.requireNonNull(contrato, "Falta la contratación");
        cambiarEstado(contrato.getId(), anterior, contrato.getEstado());
    }

    private void cambiarEstado(String id, EstadoContratacion anterior, EstadoContratacion destino) {
        String clave = normalizar(id);
        String aviso = "La contratación cambió o ya no existe. Actualiza la lista.";
        dao.conContratacionesBloqueadas(filas -> {
            Contratacion actual = filas.stream()
                    .filter(c -> c.getId().equals(clave))
                    .findFirst().orElseThrow(() -> new IllegalStateException(aviso));
            if (actual.getEstado() != anterior) throw new IllegalStateException(aviso);

            ClubService.validarCambio(actual, destino, filas);
            if (!dao.actualizarEstado(clave, anterior, destino)) throw new IllegalStateException(aviso);
        });
    }

    public void eliminar(String id) {
        if (!dao.eliminarPendiente(normalizar(id))) {
            throw new IllegalArgumentException("Solo puedes eliminar una solicitud pendiente.");
        }
    }

    private String normalizar(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Falta el código de contratación.");
        }
        return id.strip().toUpperCase(Locale.ROOT);
    }

    private void validarTexto(String texto) {
        if (texto.codePointCount(0, texto.length()) > 500) {
            throw new IllegalArgumentException("Las observaciones admiten hasta 500 caracteres.");
        }
    }
}