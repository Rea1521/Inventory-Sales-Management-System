package com.inventory.controller;

import com.inventory.dao.PurchaseDAO;
import com.inventory.dao.SupplierDAO;
import com.inventory.dao.ProductDAO;
import com.inventory.model.Purchase;
import com.inventory.model.PurchaseItem;
import com.inventory.model.Supplier;
import com.inventory.model.Product;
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
import javafx.util.Callback;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

public class PurchasesController implements Initializable {
    
    @FXML private TableView<Purchase> purchasesTable;
    @FXML private TableColumn<Purchase, String> purchaseNumberColumn;
    @FXML private TableColumn<Purchase, String> supplierColumn;
    @FXML private TableColumn<Purchase, LocalDateTime> dateColumn;
    @FXML private TableColumn<Purchase, BigDecimal> totalAmountColumn;
    @FXML private TableColumn<Purchase, String> statusColumn;
    @FXML private TableColumn<Purchase, String> paymentStatusColumn;
    
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    
    @FXML private VBox formContainer;
    @FXML private Label formTitle;
    @FXML private TextField purchaseNumberField;
    @FXML private ComboBox<Supplier> supplierCombo;
    @FXML private DatePicker purchaseDatePicker;
    @FXML private DatePicker expectedDeliveryPicker;
    @FXML private ComboBox<String> statusCombo;
    @FXML private ComboBox<String> paymentStatusCombo;
    @FXML private TextArea notesArea;
    
    @FXML private ComboBox<Product> productCombo;
    @FXML private TextField itemQuantityField;
    @FXML private TextField itemPriceField;
    @FXML private TableView<PurchaseItem> itemsTable;
    @FXML private TableColumn<PurchaseItem, String> itemProductColumn;
    @FXML private TableColumn<PurchaseItem, Integer> itemQuantityColumn;
    @FXML private TableColumn<PurchaseItem, BigDecimal> itemPriceColumn;
    @FXML private TableColumn<PurchaseItem, BigDecimal> itemTotalColumn;
    @FXML private TableColumn<PurchaseItem, Void> itemActionColumn;
    
    @FXML private Label subtotalLabel;
    @FXML private Label vatLabel;
    @FXML private Label totalLabel;
    
    private PurchaseDAO purchaseDAO;
    private SupplierDAO supplierDAO;
    private ProductDAO productDAO;
    private ObservableList<Purchase> purchaseList;
    private FilteredList<Purchase> filteredData;
    private ObservableList<PurchaseItem> currentItems;
    private Purchase currentPurchase;
    private boolean isEditMode = false;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        purchaseDAO = new PurchaseDAO();
        supplierDAO = new SupplierDAO();
        productDAO = new ProductDAO();
        currentItems = FXCollections.observableArrayList();
        
        initializeTable();
        initializeFilters();
        initializeCombos();
        loadPurchases();
        setupSearch();
        setupItemsTable();
        hideForm();
        
        // Generate purchase number
        generatePurchaseNumber();
    }
    
    private void initializeTable() {
        purchaseNumberColumn.setCellValueFactory(new PropertyValueFactory<>("purchaseNumber"));
        supplierColumn.setCellValueFactory(cellData -> {
            int supplierId = cellData.getValue().getSupplierId();
            Supplier supplier = supplierDAO.getSupplierById(supplierId);
            return new javafx.beans.property.SimpleStringProperty(
                supplier != null ? supplier.getName() : "Unknown"
            );
        });
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("purchaseDate"));
        totalAmountColumn.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        paymentStatusColumn.setCellValueFactory(new PropertyValueFactory<>("paymentStatus"));
        
        // Format date column
        dateColumn.setCellFactory(col -> new TableCell<Purchase, LocalDateTime>() {
            @Override
            protected void updateItem(LocalDateTime item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                }
            }
        });
        
        // Format currency column
        totalAmountColumn.setCellFactory(col -> new TableCell<Purchase, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("R%,.2f", item));
                }
            }
        });
        
        // Status column with styling
        statusColumn.setCellFactory(col -> new TableCell<Purchase, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if ("Pending".equals(item)) {
                        setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");
                    } else if ("Received".equals(item)) {
                        setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                    } else if ("Cancelled".equals(item)) {
                        setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
                    }
                }
            }
        });
        
        purchasesTable.getSelectionModel().selectedItemProperty().addListener(
            (obs, old, newSelection) -> {
                if (newSelection != null) {
                    editPurchase(newSelection);
                }
            }
        );
    }
    
    private void initializeFilters() {
        statusFilter.setItems(FXCollections.observableArrayList(
            "All", "Pending", "Received", "Cancelled"
        ));
        statusFilter.setValue("All");
        
        statusFilter.valueProperty().addListener((obs, old, val) -> applyFilters());
    }
    
    private void initializeCombos() {
        // Supplier combo
        List<Supplier> suppliers = supplierDAO.getAllSuppliers();
        supplierCombo.setItems(FXCollections.observableArrayList(suppliers));
        
        supplierCombo.setCellFactory(lv -> new ListCell<Supplier>() {
            @Override
            protected void updateItem(Supplier item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
        
        supplierCombo.setButtonCell(new ListCell<Supplier>() {
            @Override
            protected void updateItem(Supplier item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
        
        // Status combos
        statusCombo.setItems(FXCollections.observableArrayList(
            "Pending", "Received", "Cancelled"
        ));
        statusCombo.setValue("Pending");
        
        paymentStatusCombo.setItems(FXCollections.observableArrayList(
            "Unpaid", "Partially Paid", "Paid"
        ));
        paymentStatusCombo.setValue("Unpaid");
        
        // Product combo for items
        List<Product> products = productDAO.getAllProducts();
        productCombo.setItems(FXCollections.observableArrayList(products));
        
        productCombo.setCellFactory(lv -> new ListCell<Product>() {
            @Override
            protected void updateItem(Product item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getName() + " (Stock: " + item.getQuantity() + ")");
                }
            }
        });
        
        productCombo.setButtonCell(new ListCell<Product>() {
            @Override
            protected void updateItem(Product item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
    }
    
    private void setupItemsTable() {
        itemProductColumn.setCellValueFactory(cellData -> {
            int productId = cellData.getValue().getProductId();
            Product product = productDAO.getProductById(productId);
            return new javafx.beans.property.SimpleStringProperty(
                product != null ? product.getName() : "Unknown"
            );
        });
        itemQuantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        itemPriceColumn.setCellValueFactory(new PropertyValueFactory<>("unitPrice"));
        itemTotalColumn.setCellValueFactory(new PropertyValueFactory<>("totalPrice"));
        
        // Format currency columns
        itemPriceColumn.setCellFactory(col -> new TableCell<PurchaseItem, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format("R%,.2f", item));
            }
        });
        
        itemTotalColumn.setCellFactory(col -> new TableCell<PurchaseItem, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format("R%,.2f", item));
            }
        });
        
        // Add remove button column
        itemActionColumn.setCellFactory(new Callback<TableColumn<PurchaseItem, Void>, TableCell<PurchaseItem, Void>>() {
            @Override
            public TableCell<PurchaseItem, Void> call(TableColumn<PurchaseItem, Void> param) {
                return new TableCell<PurchaseItem, Void>() {
                    private final Button removeButton = new Button("Remove");
                    
                    {
                        removeButton.setStyle("-fx-background-color: #f44336; -fx-text-fill: white;");
                        removeButton.setOnAction(event -> {
                            PurchaseItem item = getTableView().getItems().get(getIndex());
                            currentItems.remove(item);
                            updateTotals();
                        });
                    }
                    
                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty) {
                            setGraphic(null);
                        } else {
                            setGraphic(removeButton);
                        }
                    }
                };
            }
        });
        
        itemsTable.setItems(currentItems);
    }
    
    private void loadPurchases() {
        purchaseList = FXCollections.observableArrayList(purchaseDAO.getAllPurchases());
        filteredData = new FilteredList<>(purchaseList, p -> true);
        purchasesTable.setItems(filteredData);
    }
    
    private void setupSearch() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            applyFilters();
        });
    }
    
    private void applyFilters() {
        filteredData.setPredicate(purchase -> {
            // Search filter
            if (searchField.getText() != null && !searchField.getText().isEmpty()) {
                String searchLower = searchField.getText().toLowerCase();
                Supplier supplier = supplierDAO.getSupplierById(purchase.getSupplierId());
                String supplierName = supplier != null ? supplier.getName().toLowerCase() : "";
                
                if (!purchase.getPurchaseNumber().toLowerCase().contains(searchLower) &&
                    !supplierName.contains(searchLower)) {
                    return false;
                }
            }
            
            // Status filter
            String selectedStatus = statusFilter.getValue();
            if (!"All".equals(selectedStatus) && !selectedStatus.equals(purchase.getStatus())) {
                return false;
            }
            
            return true;
        });
    }
    
    private void generatePurchaseNumber() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        String purchaseNumber = "PO-" + LocalDateTime.now().format(formatter);
        purchaseNumberField.setText(purchaseNumber);
    }
    
    @FXML
    private void handleNewPurchase() {
        currentPurchase = null;
        isEditMode = false;
        formTitle.setText("New Purchase Order");
        clearForm();
        generatePurchaseNumber();
        purchaseDatePicker.setValue(LocalDate.now());
        showForm();
    }
    
    @FXML
    private void handleEditPurchase() {
        Purchase selected = purchasesTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            editPurchase(selected);
        } else {
            AlertUtil.showWarning("No Selection", "Please select a purchase to edit.");
        }
    }
    
    private void editPurchase(Purchase purchase) {
        currentPurchase = purchase;
        isEditMode = true;
        formTitle.setText("Edit Purchase Order");
        
        // Load basic info
        purchaseNumberField.setText(purchase.getPurchaseNumber());
        
        // Find and select supplier
        Supplier supplier = supplierDAO.getSupplierById(purchase.getSupplierId());
        if (supplier != null) {
            supplierCombo.setValue(supplier);
        }
        
        purchaseDatePicker.setValue(purchase.getPurchaseDate().toLocalDate());
        statusCombo.setValue(purchase.getStatus());
        
        // Load items
        currentItems.clear();
        currentItems.addAll(purchase.getItems());
        updateTotals();
        
        showForm();
    }
    
    @FXML
    private void handleDeletePurchase() {
        Purchase selected = purchasesTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Optional<ButtonType> result = AlertUtil.showConfirmation(
                "Delete Purchase",
                "Are you sure you want to delete purchase " + selected.getPurchaseNumber() + "?"
            );
            
            if (result.isPresent() && result.get() == ButtonType.OK) {
                // Implement delete functionality
                AlertUtil.showInfo("Coming Soon", "Delete functionality will be implemented soon!");
            }
        } else {
            AlertUtil.showWarning("No Selection", "Please select a purchase to delete.");
        }
    }
    
    @FXML
    private void handleReceiveStock() {
        Purchase selected = purchasesTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            if ("Received".equals(selected.getStatus())) {
                AlertUtil.showWarning("Already Received", "This purchase has already been received.");
                return;
            }
            
            Optional<ButtonType> result = AlertUtil.showConfirmation(
                "Receive Stock",
                "Mark purchase " + selected.getPurchaseNumber() + " as received?"
            );
            
            if (result.isPresent() && result.get() == ButtonType.OK) {
                // Update status
                purchaseDAO.updatePurchaseStatus(selected.getId(), "Received");
                loadPurchases();
                AlertUtil.showInfo("Success", "Stock received successfully!");
            }
        } else {
            AlertUtil.showWarning("No Selection", "Please select a purchase to receive.");
        }
    }
    
    @FXML
    private void handleAddItem() {
        Product selected = productCombo.getValue();
        if (selected == null) {
            AlertUtil.showWarning("No Product", "Please select a product.");
            return;
        }
        
        int quantity;
        BigDecimal price;
        
        try {
            quantity = Integer.parseInt(itemQuantityField.getText());
            if (quantity <= 0) {
                AlertUtil.showWarning("Invalid Quantity", "Quantity must be positive.");
                return;
            }
        } catch (NumberFormatException e) {
            AlertUtil.showWarning("Invalid Quantity", "Please enter a valid number.");
            return;
        }
        
        try {
            price = new BigDecimal(itemPriceField.getText());
            if (price.compareTo(BigDecimal.ZERO) <= 0) {
                AlertUtil.showWarning("Invalid Price", "Price must be positive.");
                return;
            }
        } catch (NumberFormatException e) {
            AlertUtil.showWarning("Invalid Price", "Please enter a valid price.");
            return;
        }
        
        PurchaseItem item = new PurchaseItem();
        item.setProductId(selected.getId());
        item.setQuantity(quantity);
        item.setUnitPrice(price);
        item.setTotalPrice(price.multiply(BigDecimal.valueOf(quantity)));
        
        currentItems.add(item);
        updateTotals();
        
        // Clear fields
        productCombo.setValue(null);
        itemQuantityField.clear();
        itemPriceField.clear();
    }
    
    private void updateTotals() {
        BigDecimal subtotal = currentItems.stream()
            .map(PurchaseItem::getTotalPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal vat = subtotal.multiply(new BigDecimal("0.15")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(vat);
        
        subtotalLabel.setText(String.format("R%,.2f", subtotal));
        vatLabel.setText(String.format("R%,.2f", vat));
        totalLabel.setText(String.format("R%,.2f", total));
    }
    
    @FXML
    private void handleSavePurchase() {
        if (!validateForm()) {
            return;
        }
        
        Purchase purchase = currentPurchase != null ? currentPurchase : new Purchase();
        purchase.setPurchaseNumber(purchaseNumberField.getText());
        purchase.setSupplierId(supplierCombo.getValue().getId());
        purchase.setPurchaseDate(purchaseDatePicker.getValue().atStartOfDay());
        purchase.setStatus(statusCombo.getValue());
        purchase.setPaymentStatus(paymentStatusCombo.getValue());
        purchase.setNotes(notesArea.getText());
        
        // Calculate totals
        BigDecimal subtotal = currentItems.stream()
            .map(PurchaseItem::getTotalPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal vat = subtotal.multiply(new BigDecimal("0.15"));
        purchase.setTotalAmount(subtotal.add(vat));
        
        purchase.setItems(new ArrayList<>(currentItems));
        
        boolean success;
        if (!isEditMode) {
            success = purchaseDAO.addPurchase(purchase);
        } else {
            // Implement update
            success = true;
            AlertUtil.showInfo("Coming Soon", "Update functionality will be implemented soon!");
        }
        
        if (success) {
            AlertUtil.showInfo("Success", "Purchase saved successfully!");
            hideForm();
            loadPurchases();
        } else {
            AlertUtil.showError("Error", "Failed to save purchase.");
        }
    }
    
    @FXML
    private void handleCancelForm() {
        hideForm();
    }
    
    private boolean validateForm() {
        if (supplierCombo.getValue() == null) {
            AlertUtil.showWarning("Validation Error", "Please select a supplier.");
            return false;
        }
        if (purchaseDatePicker.getValue() == null) {
            AlertUtil.showWarning("Validation Error", "Please select a purchase date.");
            return false;
        }
        if (currentItems.isEmpty()) {
            AlertUtil.showWarning("Validation Error", "Please add at least one item.");
            return false;
        }
        return true;
    }
    
    private void clearForm() {
        supplierCombo.setValue(null);
        purchaseDatePicker.setValue(null);
        expectedDeliveryPicker.setValue(null);
        statusCombo.setValue("Pending");
        paymentStatusCombo.setValue("Unpaid");
        notesArea.clear();
        currentItems.clear();
        subtotalLabel.setText("R0.00");
        vatLabel.setText("R0.00");
        totalLabel.setText("R0.00");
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
        loadPurchases();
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
