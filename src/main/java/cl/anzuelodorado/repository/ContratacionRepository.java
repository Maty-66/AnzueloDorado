package cl.anzuelodorado.repository;

import cl.anzuelodorado.dao.ContratacionDAO;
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

    // El servicio del club debe validar cupos, descuentos e inventario antes del cambio.
    public void guardarEstado(Contratacion contrato, EstadoContratacion anterior) {
        Objects.requireNonNull(contrato, "Falta la contratación");
        Objects.requireNonNull(anterior, "Falta el estado anterior");
        EstadoContratacion nuevo = contrato.getEstado();
        boolean permitido = switch (anterior) {
            case PENDIENTE -> nuevo == EstadoContratacion.CONFIRMADO
                    || nuevo == EstadoContratacion.CANCELADO;
            case CONFIRMADO -> nuevo == EstadoContratacion.EN_EJECUCION
                    || nuevo == EstadoContratacion.CANCELADO;
            case EN_EJECUCION -> nuevo == EstadoContratacion.FINALIZADO
                    || nuevo == EstadoContratacion.CANCELADO;
            case FINALIZADO, CANCELADO -> false;
        };
        if (!permitido) {
            throw new IllegalArgumentException("Cambio de estado inválido.");
        }
        if (!dao.actualizarEstado(contrato.getId(), anterior, nuevo)) {
            throw new IllegalStateException("La contratación cambió o ya no existe. Recarga la lista.");
        }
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