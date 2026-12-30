module ba.unze.drivedesk.drivedesk {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires java.prefs;
    requires jbcrypt;
    requires mysql.connector.j;
    requires jakarta.mail;
    requires java.desktop;
    requires org.apache.pdfbox;
    requires org.apache.pdfbox.io;
    opens ba.unze.drivedesk.drivedesk to javafx.fxml;
    opens ba.unze.drivedesk.drivedesk.controller to javafx.fxml;
    exports ba.unze.drivedesk.drivedesk;
    exports ba.unze.drivedesk.drivedesk.controller;
}
