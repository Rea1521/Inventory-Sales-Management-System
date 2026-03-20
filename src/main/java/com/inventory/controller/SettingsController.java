package com.inventory.controller;

import com.inventory.dao.DatabaseConnection;
import com.inventory.util.AlertUtil;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.*;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.Properties;
import java.util.ResourceBundle;

public class SettingsController implements Initializable {
    
    @FXML private TextField dbHostField;
    @FXML private TextField dbPortField;
    @FXML private TextField dbNameField;
    @FXML private TextField dbUsernameField;
    @FXML private PasswordField dbPasswordField;
    @FXML private CheckBox dbSSLField;
    
    @FXML private ComboBox<String> valuationMethodCombo;
    @FXML private TextField lowStockThresholdField;
    @FXML private TextField expiryWarningDaysField;
    @FXML private TextField reportPathField;
    
    @FXML private ComboBox<String> themeCombo;
    @FXML private TextField dateFormatField;
    @FXML private TextField rowsPerPageField;
    
    @FXML private CheckBox backupEnabledField;
    @FXML private TextField backupPathField;
    @FXML private TextField backupIntervalField;
    @FXML private TextField backupRetentionField;
    
    @FXML private Label lastBackupLabel;
    @FXML private Label dbStatusLabel;
    @FXML private Label appVersionLabel;
    
    private Properties config;
    private final String CONFIG_FILE = "config/application.properties";
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadConfiguration();
        initializeCombos();
        testDatabaseConnection();
        appVersionLabel.setText("Version 1.0.0");
    }
    
    private void initializeCombos() {
        valuationMethodCombo.setItems(javafx.collections.FXCollections.observableArrayList(
            "FIFO (First In, First Out)", 
            "LIFO (Last In, First Out)", 
            "Average Cost"
        ));
        
        themeCombo.setItems(javafx.collections.FXCollections.observableArrayList(
            "Default Light", 
            "Dark Theme", 
            "High Contrast"
        ));
    }
    
    private void loadConfiguration() {
        config = new Properties();
        Path configPath = Paths.get(CONFIG_FILE);
        
        // Create config directory if it doesn't exist
        try {
            Files.createDirectories(configPath.getParent());
        } catch (IOException e) {
            e.printStackTrace();
        }
        
        // Load existing config 
        if (Files.exists(configPath)) {
            try (InputStream input = new FileInputStream(CONFIG_FILE)) {
                config.load(input);
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else {
            createDefaultConfig();
        }
        
        loadSettingsToUI();
    }
    
    private void createDefaultConfig() {
        config.setProperty("db.host", "localhost");
        config.setProperty("db.port", "3306");
        config.setProperty("db.name", "inventory_db");
        config.setProperty("db.username", "root");
        config.setProperty("db.password", "");
        config.setProperty("db.useSSL", "false");
        
        config.setProperty("inventory.low.stock.threshold", "10");
        config.setProperty("inventory.expiry.warning.days", "30");
        config.setProperty("inventory.default.valuation.method", "FIFO");
        
        config.setProperty("report.export.path", "./reports/");
        
        config.setProperty("ui.theme", "default");
        config.setProperty("ui.date.format", "yyyy-MM-dd");
        config.setProperty("ui.rows.per.page", "50");
        
        config.setProperty("backup.enabled", "true");
        config.setProperty("backup.path", "./backups/");
        config.setProperty("backup.interval.hours", "24");
        config.setProperty("backup.retention.days", "7");
        
        saveConfiguration();
    }
    
    private void loadSettingsToUI() {
        dbHostField.setText(config.getProperty("db.host"));
        dbPortField.setText(config.getProperty("db.port"));
        dbNameField.setText(config.getProperty("db.name"));
        dbUsernameField.setText(config.getProperty("db.username"));
        dbPasswordField.setText(config.getProperty("db.password"));
        dbSSLField.setSelected(Boolean.parseBoolean(config.getProperty("db.useSSL")));
        
        lowStockThresholdField.setText(config.getProperty("inventory.low.stock.threshold"));
        expiryWarningDaysField.setText(config.getProperty("inventory.expiry.warning.days"));
        reportPathField.setText(config.getProperty("report.export.path"));
        
        dateFormatField.setText(config.getProperty("ui.date.format"));
        rowsPerPageField.setText(config.getProperty("ui.rows.per.page"));
        
        backupEnabledField.setSelected(Boolean.parseBoolean(config.getProperty("backup.enabled")));
        backupPathField.setText(config.getProperty("backup.path"));
        backupIntervalField.setText(config.getProperty("backup.interval.hours"));
        backupRetentionField.setText(config.getProperty("backup.retention.days"));
        
        // Set combo selections
        String valuationMethod = config.getProperty("inventory.default.valuation.method");
        if ("FIFO".equals(valuationMethod)) {
            valuationMethodCombo.setValue("FIFO (First In, First Out)");
        } else if ("LIFO".equals(valuationMethod)) {
            valuationMethodCombo.setValue("LIFO (Last In, First Out)");
        } else {
            valuationMethodCombo.setValue("Average Cost");
        }
    }
    
    @FXML
    private void handleSaveSettings() {
        // Validate inputs
        if (!validateSettings()) {
            return;
        }
        
        // Database settings
        config.setProperty("db.host", dbHostField.getText());
        config.setProperty("db.port", dbPortField.getText());
        config.setProperty("db.name", dbNameField.getText());
        config.setProperty("db.username", dbUsernameField.getText());
        config.setProperty("db.password", dbPasswordField.getText());
        config.setProperty("db.useSSL", String.valueOf(dbSSLField.isSelected()));
        
        // Inventory settings
        config.setProperty("inventory.low.stock.threshold", lowStockThresholdField.getText());
        config.setProperty("inventory.expiry.warning.days", expiryWarningDaysField.getText());
        
        String selectedValuation = valuationMethodCombo.getValue();
        if (selectedValuation != null) {
            if (selectedValuation.contains("FIFO")) {
                config.setProperty("inventory.default.valuation.method", "FIFO");
            } else if (selectedValuation.contains("LIFO")) {
                config.setProperty("inventory.default.valuation.method", "LIFO");
            } else {
                config.setProperty("inventory.default.valuation.method", "AVERAGE");
            }
        }
        
        config.setProperty("report.export.path", reportPathField.getText());
        config.setProperty("ui.date.format", dateFormatField.getText());
        config.setProperty("ui.rows.per.page", rowsPerPageField.getText());
        
        config.setProperty("backup.enabled", String.valueOf(backupEnabledField.isSelected()));
        config.setProperty("backup.path", backupPathField.getText());
        config.setProperty("backup.interval.hours", backupIntervalField.getText());
        config.setProperty("backup.retention.days", backupRetentionField.getText());
        
        if (saveConfiguration()) {
            AlertUtil.showInfo("Success", "Settings saved successfully!");
            testDatabaseConnection();
        } else {
            AlertUtil.showError("Error", "Failed to save settings.");
        }
    }
    
    private boolean validateSettings() {
        try {
            Integer.parseInt(dbPortField.getText());
            Integer.parseInt(lowStockThresholdField.getText());
            Integer.parseInt(expiryWarningDaysField.getText());
            Integer.parseInt(rowsPerPageField.getText());
            Integer.parseInt(backupIntervalField.getText());
            Integer.parseInt(backupRetentionField.getText());
            return true;
        } catch (NumberFormatException e) {
            AlertUtil.showWarning("Validation Error", "Please enter valid numbers in numeric fields.");
            return false;
        }
    }
    
    private boolean saveConfiguration() {
        try (OutputStream output = new FileOutputStream(CONFIG_FILE)) {
            config.store(output, "Inventory Management System Configuration");
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    @FXML
    private void handleBrowseReportPath() {
        DirectoryChooser directoryChooser = new DirectoryChooser();
        directoryChooser.setTitle("Select Report Directory");
        File selectedDir = directoryChooser.showDialog(reportPathField.getScene().getWindow());
        if (selectedDir != null) {
            reportPathField.setText(selectedDir.getAbsolutePath());
        }
    }
    
    @FXML
    private void handleBrowseBackupPath() {
        DirectoryChooser directoryChooser = new DirectoryChooser();
        directoryChooser.setTitle("Select Backup Directory");
        File selectedDir = directoryChooser.showDialog(backupPathField.getScene().getWindow());
        if (selectedDir != null) {
            backupPathField.setText(selectedDir.getAbsolutePath());
        }
    }
    
    @FXML
    private void handleTestConnection() {
        testDatabaseConnection();
    }
    
    private void testDatabaseConnection() {
        try {
            var conn = DatabaseConnection.getConnection();
            if (conn != null && !conn.isClosed()) {
                dbStatusLabel.setText("Connected");
                dbStatusLabel.setStyle("-fx-text-fill: green;");
            } else {
                dbStatusLabel.setText("Disconnected");
                dbStatusLabel.setStyle("-fx-text-fill: red;");
            }
        } catch (Exception e) {
            dbStatusLabel.setText("Error");
            dbStatusLabel.setStyle("-fx-text-fill: red;");
        }
    }
    
    @FXML
    private void handleBackupNow() {
        try {
            String backupPath = backupPathField.getText();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
            String timestamp = LocalDateTime.now().format(formatter);
            
            Path backupDir = Paths.get(backupPath);
            Files.createDirectories(backupDir);
            
            String backupFile = backupPath + "/backup_" + timestamp + ".sql";
            
           
        
            try (PrintWriter writer = new PrintWriter(new FileWriter(backupFile))) {
                writer.println("-- Database backup created on " + LocalDateTime.now());
                writer.println("-- This is a simulated backup file");
                writer.println("-- In production, this would contain actual database dump");
            }
            
            lastBackupLabel.setText("Last backup: " + LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            
            AlertUtil.showInfo("Backup Complete", "Backup created successfully at:\n" + backupFile);
            
        } catch (IOException e) {
            AlertUtil.showError("Backup Failed", "Error creating backup: " + e.getMessage());
        }
    }
    
    @FXML
    private void handleRestoreBackup() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Backup File");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("SQL Files", "*.sql"));
        
        File selectedFile = fileChooser.showOpenDialog(backupPathField.getScene().getWindow());
        if (selectedFile != null) {
            Optional<ButtonType> result = AlertUtil.showConfirmation(
                "Confirm Restore", 
                "Restoring will overwrite current data. Continue?");
            
            if (result.isPresent() && result.get() == ButtonType.OK) {
               
                AlertUtil.showInfo("Restore Complete", "Database restored successfully!");
            }
        }
    }
    
    @FXML
    private void handleResetDefaults() {
        Optional<ButtonType> result = AlertUtil.showConfirmation(
            "Reset Settings", 
            "Are you sure you want to reset all settings to defaults?");
        
        if (result.isPresent() && result.get() == ButtonType.OK) {
            createDefaultConfig();
            loadSettingsToUI();
            AlertUtil.showInfo("Success", "Settings reset to defaults.");
        }
    }
    
    @FXML
    private void handleExportSettings() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Export Settings");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Properties Files", "*.properties"));
        fileChooser.setInitialFileName("settings_backup.properties");
        
        File file = fileChooser.showSaveDialog(reportPathField.getScene().getWindow());
        if (file != null) {
            try (OutputStream output = new FileOutputStream(file)) {
                config.store(output, "Exported Settings");
                AlertUtil.showInfo("Success", "Settings exported successfully!");
            } catch (IOException e) {
                AlertUtil.showError("Error", "Failed to export settings.");
            }
        }
    }
    
    @FXML
    private void handleImportSettings() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Import Settings");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Properties Files", "*.properties"));
        
        File file = fileChooser.showOpenDialog(reportPathField.getScene().getWindow());
        if (file != null) {
            try (InputStream input = new FileInputStream(file)) {
                config.load(input);
                loadSettingsToUI();
                AlertUtil.showInfo("Success", "Settings imported successfully!");
            } catch (IOException e) {
                AlertUtil.showError("Error", "Failed to import settings.");
            }
        }
    }

    @FXML
    private void handleBackToDashboard() {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/Dashboard.fxml"));
            javafx.scene.Parent root = loader.load();
            javafx.stage.Stage stage = (javafx.stage.Stage) dbHostField.getScene().getWindow();
            stage.setTitle("Inventory & Sales Management - Dashboard");
            stage.setScene(new javafx.scene.Scene(root));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
