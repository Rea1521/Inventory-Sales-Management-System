package com.inventory.controller;

import com.inventory.dao.SupplierDAO;
import com.inventory.model.Supplier;
import com.inventory.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

public class SupplierController implements Initializable {
    
    @FXML private TableView<Supplier> supplierTable;
    @FXML private TableColumn<Supplier, Integer> idColumn;
    @FXML private TableColumn<Supplier, String> nameColumn;
    @FXML private TableColumn<Supplier, String> contactColumn;
    @FXML private TableColumn<Supplier, String> emailColumn;
    @FXML private TableColumn<Supplier, String> phoneColumn;
    @FXML private TableColumn<Supplier, String> addressColumn;
    
    
    @FXML private TextField searchField;
    
    @FXML private VBox formContainer;
    @FXML private Label formTitle;
    @FXML private TextField nameField;
    @FXML private TextField contactPersonField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TextField altPhoneField;
    @FXML private TextField faxField;
    @FXML private TextArea addressField;
    @FXML private TextField cityField;
    @FXML private ComboBox<String> provinceCombo;
    @FXML private TextField postalCodeField;
    @FXML private TextField vatNumberField;
    @FXML private ComboBox<String> paymentTermsCombo;
    
    private SupplierDAO supplierDAO;
    private ObservableList<Supplier> supplierList;
    private FilteredList<Supplier> filteredData;
    private Supplier currentSupplier;
    private boolean isEditMode = false;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        supplierDAO = new SupplierDAO();
        
        initializeTable();
        initializeCombos();
        loadSuppliers();
        setupSearch();
        hideForm();
    }
    
    private void initializeTable() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        contactColumn.setCellValueFactory(new PropertyValueFactory<>("contactPerson"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phone"));
        addressColumn.setCellValueFactory(cellData -> {
            Supplier supplier = cellData.getValue();
            String address = supplier.getCity() != null ? supplier.getCity() : "";
            if (supplier.getProvince() != null) {
                address += (address.isEmpty() ? "" : ", ") + supplier.getProvince();
            }
            return new javafx.beans.property.SimpleStringProperty(address);
        });
        
        supplierTable.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldSelection, newSelection) -> {
                if (newSelection != null) {
                    editSupplier(newSelection);
                }
            }
        );
    }
    
    private void initializeCombos() {
        // Province combo
        provinceCombo.setItems(FXCollections.observableArrayList(
            "Gauteng", "Western Cape", "KwaZulu-Natal", "Eastern Cape", 
            "Free State", "Mpumalanga", "Limpopo", "North West", "Northern Cape"
        ));
        
        // Payment terms combo
        paymentTermsCombo.setItems(FXCollections.observableArrayList(
            "Cash on Delivery", "7 Days", "14 Days", "30 Days", "45 Days", "60 Days"
        ));
    }
    
    private void loadSuppliers() {
        supplierList = FXCollections.observableArrayList(supplierDAO.getAllSuppliers());
        filteredData = new FilteredList<>(supplierList, p -> true);
        supplierTable.setItems(filteredData);
    }
    
    private void setupSearch() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredData.setPredicate(supplier -> {
                if (newVal == null || newVal.isEmpty()) {
                    return true;
                }
                
                String lowerCaseFilter = newVal.toLowerCase();
                
                if (supplier.getName().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                } else if (supplier.getContactPerson() != null && 
                           supplier.getContactPerson().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                } else if (supplier.getEmail() != null && 
                           supplier.getEmail().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                } else if (supplier.getPhone() != null && 
                           supplier.getPhone().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                }
                
                return false;
            });
        });
    }
    
    @FXML
    private void handleAddSupplier() {
        currentSupplier = null;
        isEditMode = false;
        formTitle.setText("Add New Supplier");
        clearForm();
        showForm();
    }
    
    @FXML
    private void handleEditSupplier() {
        Supplier selected = supplierTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            editSupplier(selected);
        } else {
            AlertUtil.showWarning("No Selection", "Please select a supplier to edit.");
        }
    }
    
    private void editSupplier(Supplier supplier) {
        currentSupplier = supplier;
        isEditMode = true;
        formTitle.setText("Edit Supplier");
        
        nameField.setText(supplier.getName());
        contactPersonField.setText(supplier.getContactPerson());
        emailField.setText(supplier.getEmail());
        phoneField.setText(supplier.getPhone());
        altPhoneField.setText(supplier.getAlternativePhone());
        faxField.setText(supplier.getFax());
        addressField.setText(supplier.getAddress());
        cityField.setText(supplier.getCity());
        provinceCombo.setValue(supplier.getProvince());
        postalCodeField.setText(supplier.getPostalCode());
        vatNumberField.setText(supplier.getVatNumber());
        paymentTermsCombo.setValue(supplier.getPaymentTerms());
        
        showForm();
    }
    
    @FXML
    private void handleDeleteSupplier() {
        Supplier selected = supplierTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Optional<ButtonType> result = AlertUtil.showConfirmation(
                "Delete Supplier", 
                "Are you sure you want to delete " + selected.getName() + "?"
            );
            
            if (result.isPresent() && result.get() == ButtonType.OK) {
                if (supplierDAO.deleteSupplier(selected.getId())) {
                    supplierList.remove(selected);
                    AlertUtil.showInfo("Success", "Supplier deleted successfully.");
                } else {
                    AlertUtil.showError("Error", "Failed to delete supplier.");
                }
            }
        } else {
            AlertUtil.showWarning("No Selection", "Please select a supplier to delete.");
        }
    }
    
    @FXML
    private void handleSaveSupplier() {
        if (!validateForm()) {
            return;
        }
        
        Supplier supplier = currentSupplier != null ? currentSupplier : new Supplier();
        supplier.setName(nameField.getText());
        supplier.setContactPerson(contactPersonField.getText());
        supplier.setEmail(emailField.getText());
        supplier.setPhone(phoneField.getText());
        supplier.setAlternativePhone(altPhoneField.getText());
        supplier.setFax(faxField.getText());
        supplier.setAddress(addressField.getText());
        supplier.setCity(cityField.getText());
        supplier.setProvince(provinceCombo.getValue());
        supplier.setPostalCode(postalCodeField.getText());
        supplier.setVatNumber(vatNumberField.getText());
        supplier.setPaymentTerms(paymentTermsCombo.getValue());
        
        boolean success;
        if (!isEditMode) {
            success = supplierDAO.addSupplier(supplier);
            if (success) supplierList.add(supplier);
        } else {
            success = supplierDAO.updateSupplier(supplier);
            if (success) supplierTable.refresh();
        }
        
        if (success) {
            AlertUtil.showInfo("Success", "Supplier saved successfully.");
            hideForm();
            loadSuppliers();
        } else {
            AlertUtil.showError("Error", "Failed to save supplier.");
        }
    }
    
    @FXML
    private void handleCancelForm() {
        hideForm();
    }
    
    private boolean validateForm() {
        if (nameField.getText().isEmpty()) {
            AlertUtil.showWarning("Validation Error", "Supplier name is required.");
            return false;
        }
        if (emailField.getText().isEmpty()) {
            AlertUtil.showWarning("Validation Error", "Email is required.");
            return false;
        }
        return true;
    }
    
    private void clearForm() {
        nameField.clear();
        contactPersonField.clear();
        emailField.clear();
        phoneField.clear();
        altPhoneField.clear();
        faxField.clear();
        addressField.clear();
        cityField.clear();
        provinceCombo.setValue(null);
        postalCodeField.clear();
        vatNumberField.clear();
        paymentTermsCombo.setValue(null);
    }
    
    private void showForm() {
        formContainer.setVisible(true);
        formContainer.setManaged(true);
    }
    
    private void hideForm() {
        formContainer.setVisible(false);
        formContainer.setManaged(false);
        clearForm();
    }
    
    @FXML
    private void handleRefresh() {
        loadSuppliers();
    }
    
    @FXML
    private void handleViewProducts() {
        Supplier selected = supplierTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Products.fxml"));
                Parent root = loader.load();
                
                ProductController productsController = loader.getController();
                
                
                Stage stage = (Stage) searchField.getScene().getWindow();
                stage.setTitle("Inventory & Sales Management - Products");
                stage.setScene(new Scene(root));
                stage.show();
            } catch (Exception e) {
                e.printStackTrace();
                AlertUtil.showError("Navigation Error", "Could not navigate to products.");
            }
        } else {
            AlertUtil.showWarning("No Selection", "Please select a supplier to view products.");
        }
    }

    @FXML
    private void handleBackToDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) nameField.getScene().getWindow();
            stage.setTitle("Inventory & Sales Management - Dashboard");
            stage.setScene(new Scene(root));
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.showError("Navigation Error", "Could not return to dashboard.");
        }
    }
}
