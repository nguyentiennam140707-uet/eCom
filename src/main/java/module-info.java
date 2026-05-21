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
    requires com.google.gson;

    // Open all packages that FXML Loader needs via reflection
    opens com.build.ecom to javafx.fxml;
    opens com.build.ecom.Controllers to javafx.fxml;
    opens com.build.ecom.Controllers.Admin to javafx.fxml;
    opens com.build.ecom.Controllers.Client to javafx.fxml;
    opens com.build.ecom.Controllers.Client.Bidder to javafx.fxml;
    opens com.build.ecom.Controllers.Client.Seller to javafx.fxml;
    opens com.build.ecom.Controllers.Client.Components to javafx.fxml;
    opens com.build.ecom.Models to javafx.fxml;
    opens com.build.ecom.Services to javafx.fxml;
    opens com.build.ecom.Utils to javafx.fxml;
    opens com.build.ecom.Views to javafx.fxml;
    opens com.build.ecom.realtime to com.google.gson;

    exports com.build.ecom;
    exports com.build.ecom.Controllers;
    exports com.build.ecom.Controllers.Admin;
    exports com.build.ecom.Controllers.Client;
    exports com.build.ecom.Controllers.Client.Bidder;
    exports com.build.ecom.Controllers.Client.Seller;
    exports com.build.ecom.Controllers.Client.Components;
    exports com.build.ecom.Models;
    exports com.build.ecom.Services;
    exports com.build.ecom.Utils;
    exports com.build.ecom.Views;
    exports com.build.ecom.realtime;
}