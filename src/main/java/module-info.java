module com.build.ecom {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires net.synedra.validatorfx;
    requires org.kordamp.ikonli.javafx;
    requires eu.hansolo.tilesfx;

    requires java.sql;
    requires org.xerial.sqlitejdbc;

    opens com.build.ecom to javafx.fxml;
    exports com.build.ecom;
    exports com.build.ecom.Controllers;
    exports com.build.ecom.Controllers.Admin;
    exports com.build.ecom.Controllers.Client;
    exports com.build.ecom.Models;
    exports com.build.ecom.Views;
    exports com.build.ecom.Models.item;
}