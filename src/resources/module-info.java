module com.inventory {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.base;
    requires javafx.graphics;
    requires java.sql;
    requires mysql.connector.java;
    requires itextpdf;
    requires org.apache.poi.ooxml;
    requires org.controlsfx.controls;
    requires org.slf4j;
    
    opens com.inventory to javafx.fxml;
    opens com.inventory.controller to javafx.fxml;
    opens com.inventory.model to javafx.base;
    
    exports com.inventory;
    exports com.inventory.controller;
    exports com.inventory.model;
    exports com.inventory.dao;
    exports com.inventory.service;
    exports com.inventory.util;
}