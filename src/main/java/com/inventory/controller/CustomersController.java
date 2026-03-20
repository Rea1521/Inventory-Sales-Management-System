package com.inventory.controller;

import com.inventory.dao.CustomerDAO;
import com.inventory.model.Customer;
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

public class CustomersController implements Initializable {
    
    @FXML private TableView<Customer> customersTable;
    @FXML private TableColumn<Customer, Integer> idColumn;
    @FXML private TableColumn<Customer, String> nameColumn;
    @FXML private TableColumn<Customer, String> companyColumn;
    @FXML private TableColumn<Customer, String> emailColumn;
    @FXML private TableColumn<Customer, String> phoneColumn;
    @FXML private TableColumn<Customer, String> cityColumn;
    @FXML private TableColumn<Customer, String> typeColumn;
    @FXML private TableColumn<Customer, Integer> pointsColumn;
    
    @FXML private TextField searchField;
    @FXML private ComboBox<String> typeFilter;
    
    @FXML private VBox formContainer;
    @FXML private Label formTitle;
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField companyField;
    @FXML private TextField idNumberField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TextField altPhoneField;
    @FXML private TextField addressField;
    @FXML private TextField cityField;
    @FXML private ComboBox<String> provinceCombo;
    @FXML private TextField postalCodeField;
    @FXML private ComboBox<String> customerTypeCombo;
    @FXML private TextField loyaltyPointsField;
    
    private CustomerDAO customerDAO;
    private ObservableList<Customer> customerList;
    private FilteredList<Customer> filteredData;
    private Customer currentCustomer;
    private boolean isEditMode = false;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        customerDAO = new CustomerDAO();
        
        initializeTable();
        initializeCombos();
        loadCustomers();
        setupSearch();
        hideForm();
    }
    
    private void initializeTable() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty(cellData.getValue().getFullName()));
        companyColumn.setCellValueFactory(new PropertyValueFactory<>("companyName"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phone"));
        cityColumn.setCellValueFactory(new PropertyValueFactory<>("city"));
        typeColumn.setCellValueFactory(new PropertyValueFactory<>("customerType"));
        pointsColumn.setCellValueFactory(new PropertyValueFactory<>("loyaltyPoints"));
        
        customersTable.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldSelection, newSelection) -> {
                if (newSelection != null) {
                    editCustomer(newSelection);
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
        
        // Customer type combo
        customerTypeCombo.setItems(FXCollections.observableArrayList(
            "Retail", "Wholesale", "Trade"
        ));
        customerTypeCombo.setValue("Retail");
        
        // Filter combo
        typeFilter.setItems(FXCollections.observableArrayList(
            "All Types", "Retail", "Wholesale", "Trade"
        ));
        typeFilter.setValue("All Types");
        
        typeFilter.valueProperty().addListener((obs, old, val) -> applyFilters());
    }
    
    private void loadCustomers() {
        customerList = FXCollections.observableArrayList(customerDAO.getAllCustomers());
        filteredData = new FilteredList<>(customerList, p -> true);
        customersTable.setItems(filteredData);
    }
    
    private void setupSearch() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            applyFilters();
        });
    }
    
    private void applyFilters() {
        filteredData.setPredicate(customer -> {
            // Search filter
            if (searchField.getText() != null && !searchField.getText().isEmpty()) {
                String searchLower = searchField.getText().toLowerCase();
                String fullName = customer.getFullName().toLowerCase();
                String email = customer.getEmail() != null ? customer.getEmail().toLowerCase() : "";
                String phone = customer.getPhone() != null ? customer.getPhone().toLowerCase() : "";
                String company = customer.getCompanyName() != null ? customer.getCompanyName().toLowerCase() : "";
                
                if (!fullName.contains(searchLower) && !email.contains(searchLower) && 
                    !phone.contains(searchLower) && !company.contains(searchLower)) {
                    return false;
                }
            }
            
            // Type filter
            String selectedType = typeFilter.getValue();
            if (!"All Types".equals(selectedType) && !selectedType.equals(customer.getCustomerType())) {
                return false;
            }
            
            return true;
        });
    }
    
    @FXML
    private void handleAddCustomer() {
        currentCustomer = null;
        isEditMode = false;
        formTitle.setText("Add New Customer");
        clearForm();
        showForm();
    }
    
    @FXML
    private void handleEditCustomer() {
        Customer selected = customersTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            editCustomer(selected);
        } else {
            AlertUtil.showWarning("No Selection", "Please select a customer to edit.");
        }
    }
    
    private void editCustomer(Customer customer) {
        currentCustomer = customer;
        isEditMode = true;
        formTitle.setText("Edit Customer");
        
        firstNameField.setText(customer.getFirstName());
        lastNameField.setText(customer.getLastName());
        companyField.setText(customer.getCompanyName());
        idNumberField.setText(customer.getIdNumber());
        emailField.setText(customer.getEmail());
        phoneField.setText(customer.getPhone());
        altPhoneField.setText(customer.getAlternativePhone());
        addressField.setText(customer.getAddress());
        cityField.setText(customer.getCity());
        provinceCombo.setValue(customer.getProvince());
        postalCodeField.setText(customer.getPostalCode());
        customerTypeCombo.setValue(customer.getCustomerType());
        loyaltyPointsField.setText(String.valueOf(customer.getLoyaltyPoints()));
        
        showForm();
    }
    
    @FXML
    private void handleDeleteCustomer() {
        Customer selected = customersTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Optional<ButtonType> result = AlertUtil.showConfirmation(
                "Delete Customer",
                "Are you sure you want to delete " + selected.getFullName() + "?"
            );
            
            if (result.isPresent() && result.get() == ButtonType.OK) {
                if (customerDAO.deleteCustomer(selected.getId())) {
                    customerList.remove(selected);
                    AlertUtil.showInfo("Success", "Customer deleted successfully.");
                } else {
                    AlertUtil.showError("Error", "Failed to delete customer.");
                }
            }
        } else {
            AlertUtil.showWarning("No Selection", "Please select a customer to delete.");
        }
    }
    
    @FXML
    private void handleSaveCustomer() {
        if (!validateForm()) {
            return;
        }
        
        Customer customer = currentCustomer != null ? currentCustomer : new Customer();
        customer.setFirstName(firstNameField.getText());
        customer.setLastName(lastNameField.getText());
        customer.setCompanyName(companyField.getText());
        customer.setIdNumber(idNumberField.getText());
        customer.setEmail(emailField.getText());
        customer.setPhone(phoneField.getText());
        customer.setAlternativePhone(altPhoneField.getText());
        customer.setAddress(addressField.getText());
        customer.setCity(cityField.getText());
        customer.setProvince(provinceCombo.getValue());
        customer.setPostalCode(postalCodeField.getText());
        customer.setCustomerType(customerTypeCombo.getValue());
        
        try {
            int points = Integer.parseInt(loyaltyPointsField.getText());
            customer.setLoyaltyPoints(points);
        } catch (NumberFormatException e) {
            customer.setLoyaltyPoints(0);
        }
        
        boolean success;
        if (!isEditMode) {
            success = customerDAO.addCustomer(customer);
            if (success) customerList.add(customer);
        } else {
            success = customerDAO.updateCustomer(customer);
            if (success) customersTable.refresh();
        }
        
        if (success) {
            AlertUtil.showInfo("Success", "Customer saved successfully.");
            hideForm();
            loadCustomers();
        } else {
            AlertUtil.showError("Error", "Failed to save customer.");
        }
    }
    
    @FXML
    private void handleCancelForm() {
        hideForm();
    }
    
    private boolean validateForm() {
        if (firstNameField.getText().isEmpty()) {
            AlertUtil.showWarning("Validation Error", "First name is required.");
            return false;
        }
        if (lastNameField.getText().isEmpty()) {
            AlertUtil.showWarning("Validation Error", "Last name is required.");
            return false;
        }
        if (emailField.getText().isEmpty()) {
            AlertUtil.showWarning("Validation Error", "Email is required.");
            return false;
        }
        if (phoneField.getText().isEmpty()) {
            AlertUtil.showWarning("Validation Error", "Phone number is required.");
            return false;
        }
        return true;
    }
    
    private void clearForm() {
        firstNameField.clear();
        lastNameField.clear();
        companyField.clear();
        idNumberField.clear();
        emailField.clear();
        phoneField.clear();
        altPhoneField.clear();
        addressField.clear();
        cityField.clear();
        provinceCombo.setValue(null);
        postalCodeField.clear();
        customerTypeCombo.setValue("Retail");
        loyaltyPointsField.setText("0");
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
        loadCustomers();
    }
    
    @FXML
    private void handleBackToDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) searchField.getScene().getWindow();
            stage.setTitle("Inventory & Sales Management - Dashboard");
            stage.setScene(new Scene(root));
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.showError("Navigation Error", "Could not return to dashboard: " + e.getMessage());
        }
    }
}
