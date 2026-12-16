package cl.anzuelodorado.model;

public class Cliente {

    // ATRIBUTOS
    private final String codigo; // Se asigna una sola vez
    private String nombre; // Se puede modificar

    // CONSTRUCTOR
    public Cliente(String codigo, String nombre) {

        // Comprueba que exista un código
        if (codigo == null) {
            throw new IllegalArgumentException("El código es obligatorio");
        }

        // Comprueba el formato del código
        if (!codigo.matches("CLI-[0-9]{4}")) {
            throw new IllegalArgumentException("El código debe tener el formato CLI-0001");
        }

        this.codigo = codigo; // Guarda el código
        setNombre(nombre); // Valida y guarda el nombre
    }

    // GETTERS
    public String getCodigo() {
        return codigo; // Devuelve el código
    }

    public String getNombre() {
        return nombre; // Devuelve el nombre
    }

    // SETTER
    public void setNombre(String nombre) {

        // Comprueba que el nombre no sea nulo
        if (nombre == null) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }

        // Comprueba que el nombre no esté vacío
        if (nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }

        // Elimina los espacios de los extremos
        this.nombre = nombre.trim();
    }
}