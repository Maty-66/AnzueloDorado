package cl.anzuelodorado.service;

import cl.anzuelodorado.model.ArriendoBote;
import cl.anzuelodorado.model.Cliente;
import cl.anzuelodorado.model.Contratacion;
import cl.anzuelodorado.model.EstadoContratacion;
import cl.anzuelodorado.model.Suscripcion;
import cl.anzuelodorado.model.TipoAnzuelo;
import cl.anzuelodorado.model.TipoBote;
import cl.anzuelodorado.model.TipoPlan;
import cl.anzuelodorado.model.VentaAnzuelo;

import java.time.LocalDate;
import java.util.Collection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static cl.anzuelodorado.model.EstadoContratacion.*;

// La sesión en memoria y el repositorio de MySQL comparten las reglas de confirmación.
public final class ClubService {

    // Cada mapa permite buscar por código y conserva el orden de registro.
    private final Map<String, Cliente> clientes = new LinkedHashMap<>();
    private final Map<String, Contratacion> contrataciones = new LinkedHashMap<>();
    private final Map<String, Suscripcion> planPorCliente = new LinkedHashMap<>();
    private final Map<String, Integer> ultimoNumero = new LinkedHashMap<>();
    private int siguienteCliente = 1;

    // 1. CLIENTES

    public String generarSiguienteCodigoCliente() {
        while (siguienteCliente <= 9999) {
            String codigo = String.format(Locale.ROOT, "CLI-%04d", siguienteCliente);
            if (!clientes.containsKey(codigo)) {
                return codigo;
            }
            siguienteCliente++;
        }
        throw new IllegalStateException("Se agotaron los códigos de cliente de cuatro dígitos");
    }

    // Sobrecarga. Podemos dejar que el club genere el código o indicar uno.
    public Cliente registrarCliente(String nombre) {
        return registrarCliente(generarSiguienteCodigoCliente(), nombre);
    }

    public Cliente registrarCliente(String codigo, String nombre) {
        String clave = normalizar(codigo);
        if (clientes.containsKey(clave)) {
            throw new IllegalArgumentException("Ya existe el cliente " + clave);
        }
        Cliente cliente = new Cliente(clave, nombre);
        clientes.put(clave, cliente);
        return cliente;
    }

    public Cliente buscarClientePorCodigo(String codigo) {
        return clientes.get(normalizar(codigo));
    }

    private Cliente exigirCliente(String codigo) {
        Cliente cliente = buscarClientePorCodigo(codigo);
        if (cliente == null) {
            throw new IllegalArgumentException("Primero registra al cliente");
        }
        return cliente;
    }

    public void actualizarNombreCliente(String codigo, String nombre) {
        exigirCliente(codigo).setNombre(nombre);
    }

    public List<Cliente> listarClientes() {
        return List.copyOf(clientes.values());
    }

    public List<Cliente> buscarClientes(String filtro) {
        String texto = normalizar(filtro);
        List<Cliente> resultado = new ArrayList<>();
        for (Cliente cliente : clientes.values()) {
            String datos = cliente.getCodigo() + " " + cliente.getNombre();
            if (normalizar(datos).contains(texto)) {
                resultado.add(cliente);
            }
        }
        return List.copyOf(resultado);
    }

    // 2. CREAR SOLICITUDES
    // Se registran como PENDIENTE. Todavía no ocupan cupos ni descuentan inventario.

    public Suscripcion crearSuscripcion(String codigo, TipoPlan plan, int meses, String observaciones) {
        Cliente cliente = exigirCliente(codigo);
        Suscripcion solicitud = new Suscripcion(siguienteId("SUS"), cliente, plan, meses, observaciones);
        guardarPendiente(solicitud);
        return solicitud;
    }

    public ArriendoBote crearArriendoBote(String codigo, TipoBote tipo, int horas, String observaciones) {
        Cliente cliente = exigirCliente(codigo);
        ArriendoBote arriendo = new ArriendoBote(siguienteId("BOT"), cliente, tipo, horas, observaciones);
        guardarPendiente(arriendo);
        return arriendo;
    }

    public VentaAnzuelo crearVentaAnzuelo(String codigo, TipoAnzuelo tipo, int cantidad, String observaciones) {
        Cliente cliente = exigirCliente(codigo);
        VentaAnzuelo venta = new VentaAnzuelo(siguienteId("ANZ"), cliente, tipo, cantidad, observaciones);
        guardarPendiente(venta);
        return venta;
    }

    // Cada tipo tiene su propia secuencia. Un dato inválido no consume un número.
    private String siguienteId(String tipo) {
        int numero = ultimoNumero.getOrDefault(tipo, 0) + 1;
        if (numero > 9999) {
            throw new IllegalStateException("Se agotaron los códigos de " + tipo);
        }
        return String.format(Locale.ROOT, "AD-%s-%04d", tipo, numero);
    }

    private void guardarPendiente(Contratacion solicitud) {
        String id = solicitud.getId();
        String tipo = id.split("-")[1];
        contrataciones.put(id, solicitud);
        ultimoNumero.put(tipo, ultimoNumero.getOrDefault(tipo, 0) + 1);
    }

    // 3. ESTADOS

    public void confirmar(String id) {
        cambiarEstadoContratacion(id, CONFIRMADO);
    }

    public void cambiarEstadoContratacion(String id, EstadoContratacion nuevoEstado) {
        Contratacion solicitud = buscarContratacionPorId(id);
        if (solicitud == null) {
            throw new IllegalArgumentException("No existe la contratación " + id);
        }
        EstadoContratacion anterior = solicitud.getEstado();
        validarCambio(solicitud, nuevoEstado, contrataciones.values());
        if (nuevoEstado == CONFIRMADO) registrarEnMemoria(solicitud);
        solicitud.actualizarEstado(nuevoEstado);

        // Al cancelar una solicitud pendiente todavía no hay recursos que liberar.
        if (!solicitud.estaActiva() && anterior != PENDIENTE) {
            liberarRecursos(solicitud);
        }
    }

    private static boolean puedeCambiar(EstadoContratacion actual, EstadoContratacion destino) {
        if (destino == CANCELADO) {
            return actual != FINALIZADO && actual != CANCELADO;
        }
        return switch (actual) {
            case PENDIENTE -> destino == CONFIRMADO;
            case CONFIRMADO -> destino == EN_EJECUCION;
            case EN_EJECUCION -> destino == FINALIZADO;
            case FINALIZADO, CANCELADO -> false;
        };
    }

    public static List<EstadoContratacion> estadosPermitidos(EstadoContratacion actual) {
        List<EstadoContratacion> opciones = new ArrayList<>();
        for (EstadoContratacion destino : EstadoContratacion.values()) {
            if (puedeCambiar(actual, destino)) opciones.add(destino);
        }
        return opciones;
    }

    // El DAO puede devolver objetos Cliente distintos para el mismo código.
    public static void validarCambio(Contratacion solicitud, EstadoContratacion destino,
                                     Collection<Contratacion> registradas) {
        if (destino == null || !puedeCambiar(solicitud.getEstado(), destino)) {
            throw new IllegalStateException("No se puede pasar de " + solicitud.getEstado() + " a " + destino);
        }
        if (destino != CONFIRMADO) return;

        String codigo = solicitud.getCliente().getCodigo();
        LocalDate hoy = LocalDate.now();
        int usados = 0;
        int arriendos = 0;
        for (Contratacion c : registradas) {
            if (c.getEstado() == PENDIENTE || c.getEstado() == CANCELADO) continue;
            boolean mismoCliente = codigo.equals(c.getCliente().getCodigo());

            if (solicitud instanceof Suscripcion plan && c instanceof Suscripcion s && s.vigenteEn(hoy)) {
                if (mismoCliente) throw new IllegalStateException("El cliente ya tiene una suscripción vigente.");
                if (plan.getTipoPlan() == s.getTipoPlan()) usados++;
            } else if (solicitud instanceof ArriendoBote bote && c instanceof ArriendoBote b && c.estaActiva()) {
                if (mismoCliente) arriendos++;
                if (bote.getTipoBote() == b.getTipoBote()) usados++;
            } else if (solicitud instanceof VentaAnzuelo venta && c instanceof VentaAnzuelo v
                    && venta.getTipoAnzuelo() == v.getTipoAnzuelo()) {
                // Una venta finalizada sigue descontando existencias.
                usados += v.getCantidad();
            }
        }
        if (arriendos >= Cliente.MAX_ARRIENDOS_ACTIVOS) {
            throw new IllegalStateException("El cliente ya tiene dos arriendos activos.");
        }
        if (!solicitud.verificarDisponibilidad(usados)) {
            throw new IllegalStateException("Sin cupo o stock suficiente para " + solicitud.getDetalle() + ".");
        }
    }

    // En MySQL los recursos se calculan a partir de los estados guardados.
    private void registrarEnMemoria(Contratacion solicitud) {
        Cliente cliente = solicitud.getCliente();
        if (solicitud instanceof Suscripcion s) {
            if (cliente.tieneSuscripcionActiva()) {
                throw new IllegalStateException("El cliente ya tiene una suscripción vigente.");
            }
            cliente.registrarSuscripcion(s.getTipoPlan(), s.getMeses());
            planPorCliente.put(cliente.getCodigo(), s);
        } else if (solicitud instanceof ArriendoBote) {
            cliente.incrementarArriendosActivos();
        } else if (solicitud instanceof VentaAnzuelo) {
            cliente.registrarCompra(solicitud.getId());
        }
    }

    private void liberarRecursos(Contratacion solicitud) {
        Cliente cliente = solicitud.getCliente();
        if (solicitud instanceof ArriendoBote) {
            cliente.decrementarArriendosActivos();
        } else if (solicitud instanceof Suscripcion suscripcion) {
            // Cerrar un plan antiguo no debe cancelar uno nuevo.
            if (planPorCliente.remove(cliente.getCodigo(), suscripcion)) {
                cliente.cancelarSuscripcion();
            }
        }
        // Las ventas canceladas quedan en el historial y dejan de descontar stock.
    }

    // 4. CUPOS E INVENTARIO

    public int contarSuscripcionesActivas(TipoPlan plan) {
        int total = 0;
        for (Suscripcion suscripcion : planPorCliente.values()) {
            Cliente cliente = suscripcion.getCliente();
            if (cliente.tieneSuscripcionActiva() && cliente.getPlan() == plan) {
                total++;
            }
        }
        return total;
    }

    public int obtenerCuposDisponiblesPlan(TipoPlan plan) {
        if (plan == null) return 0;
        return plan.getCapacidadMaxima() - contarSuscripcionesActivas(plan);
    }

    public int contarBotesEnUso(TipoBote tipo) {
        int total = 0;
        for (Contratacion c : contrataciones.values()) {
            if (c instanceof ArriendoBote arriendo && arriendo.getTipoBote() == tipo
                    && c.estaActiva() && c.getEstado() != PENDIENTE) {
                total++;
            }
        }
        return total;
    }

    public int obtenerBotesDisponibles(TipoBote tipo) {
        if (tipo == null) return 0;
        return tipo.getCapacidadMaxima() - contarBotesEnUso(tipo);
    }

    // Las ventas finalizadas también consumen inventario.
    public int contarAnzuelosVendidos(TipoAnzuelo tipo) {
        int total = 0;
        for (Contratacion c : contrataciones.values()) {
            if (c instanceof VentaAnzuelo venta && venta.getTipoAnzuelo() == tipo && cuentaParaTotal(c)) {
                total += venta.getCantidad();
            }
        }
        return total;
    }

    public int obtenerStockDisponibleAnzuelos(TipoAnzuelo tipo) {
        if (tipo == null) return 0;
        return tipo.getInventarioMaximo() - contarAnzuelosVendidos(tipo);
    }

    // 5. CONSULTAS

    public Contratacion buscarContratacionPorId(String id) {
        return contrataciones.get(normalizar(id));
    }

    public List<Contratacion> listarContrataciones() {
        return List.copyOf(contrataciones.values());
    }

    public List<Contratacion> filtrarContrataciones(String texto, String tipoServicio, EstadoContratacion estado) {
        String filtro = normalizar(texto);
        String tipo = normalizar(tipoServicio);
        List<Contratacion> resultado = new ArrayList<>();
        for (Contratacion c : contrataciones.values()) {
            if (estado != null && c.getEstado() != estado) continue;
            if (!tipo.isEmpty() && !tipo.equals("TODOS") && !normalizar(c.getTipoServicio()).equals(tipo)) {
                continue;
            }
            String datos = c.getId() + " " + c.getCliente().getCodigo() + " "
                    + c.getCliente().getNombre() + " " + c.getDetalle();
            if (normalizar(datos).contains(filtro)) {
                resultado.add(c);
            }
        }
        return List.copyOf(resultado);
    }

    private boolean cuentaParaTotal(Contratacion c) {
        return c.getEstado() != PENDIENTE && c.getEstado() != CANCELADO;
    }

    // Polimorfismo. Cada tipo de contratación calcula su propio precio.
    public double calcularIngresosTotales() {
        double total = 0;
        for (Contratacion c : contrataciones.values()) {
            if (cuentaParaTotal(c)) {
                total += c.calcularPrecioTotal();
            }
        }
        return total;
    }

    private static String normalizar(String texto) {
        return texto == null ? "" : texto.strip().toUpperCase(Locale.ROOT);
    }
}