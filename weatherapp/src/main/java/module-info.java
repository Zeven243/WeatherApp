module com.weatherapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires java.net.http;
    requires com.google.gson;

    opens com.weatherapp to javafx.fxml;
    exports com.weatherapp;
}