module cl.anzuelodorado {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    exports cl.anzuelodorado;
    opens cl.anzuelodorado.controller to javafx.fxml;
}