package com.inventory.controller;

import com.inventory.dao.ProductDAO;
import com.inventory.dao.SupplierDAO;
import com.inventory.model.Product;
import com.inventory.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

import javafx.scene.control.ChoiceDialog;
import javafx.stage.FileChooser;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// iText imports for PDF
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;

public class ProductController implements Initializable {
    
    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product, Integer> idColumn;
    @FXML private TableColumn<Product, String> nameColumn;
    @FXML private TableColumn<Product, String> skuColumn;
    @FXML private TableColumn<Product, String> categoryColumn;
    @FXML private TableColumn<Product, BigDecimal> priceColumn;
    @FXML private TableColumn<Product, Integer> quantityColumn;
    @FXML private TableColumn<Product, String> statusColumn;
    
    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<String> statusFilter;
    
    @FXML private VBox formContainer;
    @FXML private TextField nameField;
    @FXML private TextField skuField;
    @FXML private TextArea descriptionArea;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private TextField priceField;
    @FXML private TextField costField;
    @FXML private TextField quantityField;
    @FXML private TextField reorderLevelField;
    @FXML private ComboBox<String> supplierCombo;
    @FXML private Label formTitle;
    
    private ProductDAO productDAO;
    private SupplierDAO supplierDAO;
    private ObservableList<Product> productList;
    private FilteredList<Product> filteredData;
    private Product currentProduct;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        productDAO = new ProductDAO();
        supplierDAO = new SupplierDAO();
        
        initializeTable();
        initializeFilters();
        loadProducts();
        setupSearch();
        hideForm();
    }
    
    private void initializeTable() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        skuColumn.setCellValueFactory(new PropertyValueFactory<>("sku"));
        categoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        
        statusColumn.setCellFactory(col -> new TableCell<Product, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Product product = getTableView().getItems().get(getIndex());
                    Label statusLabel = new Label(product.isLowStock() ? "Low Stock" : "In Stock");
                    statusLabel.getStyleClass().add("status-badge");
                    statusLabel.getStyleClass().add(product.isLowStock() ? "warning" : "good");
                    setGraphic(statusLabel);
                    setText(null);
                }
            }
        });
        
        productTable.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldSelection, newSelection) -> {
                if (newSelection != null) {
                    editProduct(newSelection);
                }
            }
        );
    }
    
    private void initializeFilters() {
        categoryFilter.setItems(FXCollections.observableArrayList(
            "All Categories", "Electronics", "Accessories", "Office Supplies", "Furniture"));
        categoryFilter.setValue("All Categories");
        
        statusFilter.setItems(FXCollections.observableArrayList(
            "All Status", "In Stock", "Low Stock", "Out of Stock"));
        statusFilter.setValue("All Status");
        
        categoryFilter.valueProperty().addListener((obs, old, val) -> applyFilters());
        statusFilter.valueProperty().addListener((obs, old, val) -> applyFilters());
        
        // Form combos
        categoryCombo.setItems(FXCollections.observableArrayList(
            "Electronics", "Accessories", "Office Supplies", "Furniture", "Other"));
        loadSuppliers();
    }
    
    private void loadSuppliers() {
        supplierDAO.getAllSuppliers().forEach(supplier -> 
            supplierCombo.getItems().add(supplier.getName()));
    }
    
    private void loadProducts() {
        productList = FXCollections.observableArrayList(productDAO.getAllProducts());
        filteredData = new FilteredList<>(productList, p -> true);
        
        SortedList<Product> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(productTable.comparatorProperty());
        
        productTable.setItems(sortedData);
    }
    
    private void setupSearch() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredData.setPredicate(product -> {
                if (newVal == null || newVal.isEmpty()) {
                    return applyCategoryAndStatusFilter(product);
                }
                
                String lowerCaseFilter = newVal.toLowerCase();
                
                if (product.getName().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                } else if (product.getSku() != null && 
                           product.getSku().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                } else if (product.getCategory() != null && 
                           product.getCategory().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                }
                
                return false;
            });
        });
    }
    
    private boolean applyCategoryAndStatusFilter(Product product) {
        // Category filter
        String selectedCategory = categoryFilter.getValue();
        if (!"All Categories".equals(selectedCategory) && 
            !selectedCategory.equals(product.getCategory())) {
            return false;
        }
        
        // Status filter
        String selectedStatus = statusFilter.getValue();
        if (!"All Status".equals(selectedStatus)) {
            switch (selectedStatus) {
                case "In Stock":
                    if (product.getQuantity() <= product.getReorderLevel()) return false;
                    break;
                case "Low Stock":
                    if (!product.isLowStock()) return false;
                    break;
                case "Out of Stock":
                    if (product.getQuantity() > 0) return false;
                    break;
            }
        }
        
        return true;
    }
    
    private void applyFilters() {
        filteredData.setPredicate(this::applyCategoryAndStatusFilter);
    }
    
    @FXML
    private void handleAddProduct() {
        currentProduct = null;
        formTitle.setText("Add New Product");
        clearForm();
        showForm();
    }
    
    @FXML
    private void handleEditProduct() {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            editProduct(selected);
        } else {
            AlertUtil.showWarning("No Selection", "Please select a product to edit.");
        }
    }
    
    private void editProduct(Product product) {
        currentProduct = product;
        formTitle.setText("Edit Product");
        
        nameField.setText(product.getName());
        skuField.setText(product.getSku());
        descriptionArea.setText(product.getDescription());
        categoryCombo.setValue(product.getCategory());
        priceField.setText(product.getPrice() != null ? product.getPrice().toString() : "");
        costField.setText(product.getCost() != null ? product.getCost().toString() : "");
        quantityField.setText(String.valueOf(product.getQuantity()));
        reorderLevelField.setText(String.valueOf(product.getReorderLevel()));
        
        showForm();
    }
    
    @FXML
    private void handleDeleteProduct() {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Optional<ButtonType> result = AlertUtil.showConfirmation(
                "Delete Product", 
                "Are you sure you want to delete " + selected.getName() + "?"
            );
            
            if (result.isPresent() && result.get() == ButtonType.OK) {
                if (productDAO.deleteProduct(selected.getId())) {
                    productList.remove(selected);
                    AlertUtil.showInfo("Success", "Product deleted successfully.");
                } else {
                    AlertUtil.showError("Error", "Failed to delete product.");
                }
            }
        } else {
            AlertUtil.showWarning("No Selection", "Please select a product to delete.");
        }
    }
    
    @FXML
    private void handleSaveProduct() {
        if (!validateForm()) {
            return;
        }
        
        try {
            Product product = currentProduct != null ? currentProduct : new Product();
            product.setName(nameField.getText());
            product.setSku(skuField.getText());
            product.setDescription(descriptionArea.getText());
            product.setCategory(categoryCombo.getValue());
            product.setPrice(new BigDecimal(priceField.getText()));
            product.setCost(new BigDecimal(costField.getText()));
            product.setQuantity(Integer.parseInt(quantityField.getText()));
            product.setReorderLevel(Integer.parseInt(reorderLevelField.getText()));
            
            boolean success;
            if (currentProduct == null) {
                success = productDAO.addProduct(product);
                if (success) productList.add(product);
            } else {
                success = productDAO.updateProduct(product);
                if (success) productTable.refresh();
            }
            
            if (success) {
                AlertUtil.showInfo("Success", "Product saved successfully.");
                hideForm();
                loadProducts(); // Refresh list
            } else {
                AlertUtil.showError("Error", "Failed to save product.");
            }
        } catch (NumberFormatException e) {
            AlertUtil.showError("Invalid Input", "Please enter valid numbers for price, cost, and quantity.");
        }
    }
    
    @FXML
    private void handleCancelForm() {
        hideForm();
    }
    
    private boolean validateForm() {
        if (nameField.getText().isEmpty()) {
            AlertUtil.showWarning("Validation Error", "Product name is required.");
            return false;
        }
        if (skuField.getText().isEmpty()) {
            AlertUtil.showWarning("Validation Error", "SKU is required.");
            return false;
        }
        if (categoryCombo.getValue() == null) {
            AlertUtil.showWarning("Validation Error", "Category is required.");
            return false;
        }
        try {
            new BigDecimal(priceField.getText());
            new BigDecimal(costField.getText());
            Integer.parseInt(quantityField.getText());
            Integer.parseInt(reorderLevelField.getText());
        } catch (NumberFormatException e) {
            AlertUtil.showWarning("Validation Error", "Invalid number format.");
            return false;
        }
        return true;
    }
    
    private void clearForm() {
        nameField.clear();
        skuField.clear();
        descriptionArea.clear();
        categoryCombo.setValue(null);
        priceField.clear();
        costField.clear();
        quantityField.clear();
        reorderLevelField.clear();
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
        loadProducts();
    }
    
    @FXML
private void handleExport() {
    // Create a choice dialog for export format
    ChoiceDialog<String> formatDialog = new ChoiceDialog<>("CSV", "CSV", "PDF", "Both");
    formatDialog.setTitle("Export Products");
    formatDialog.setHeaderText("Select Export Format");
    formatDialog.setContentText("Format:");
    
    Optional<String> formatResult = formatDialog.showAndWait();
    
    if (formatResult.isPresent()) {
        String format = formatResult.get();
        
        // Create file chooser
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Export Products");
        
        // Set initial file name with timestamp
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        
        if (format.equals("CSV") || format.equals("Both")) {
            fileChooser.getExtensionFilters().clear();
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            fileChooser.setInitialFileName("products_export_" + timestamp + ".csv");
            
            File csvFile = fileChooser.showSaveDialog(productTable.getScene().getWindow());
            if (csvFile != null) {
                exportToCSV(csvFile);
            }
        }
        
        if (format.equals("PDF") || format.equals("Both")) {
            fileChooser.getExtensionFilters().clear();
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
            fileChooser.setInitialFileName("products_export_" + timestamp + ".pdf");
            
            File pdfFile = fileChooser.showSaveDialog(productTable.getScene().getWindow());
            if (pdfFile != null) {
                exportToPDF(pdfFile);
            }
        }
    }
}

/**
 * Export products to CSV file
 */
private void exportToCSV(File file) {
    try (PrintWriter writer = new PrintWriter(new FileWriter(file))) {
        // Get current filtered/sorted data
        ObservableList<Product> productsToExport = productTable.getItems();
        
        // Write CSV header
        writer.println("ID,Name,SKU,Category,Price,Cost,Quantity,Reorder Level,Status,Profit Margin");
        
        // Write product data
        for (Product product : productsToExport) {
            writer.printf("%d,%s,%s,%s,%.2f,%.2f,%d,%d,%s,%.2f%%%n",
                product.getId(),
                escapeCSV(product.getName()),
                escapeCSV(product.getSku()),
                escapeCSV(product.getCategory()),
                product.getPrice(),
                product.getCost(),
                product.getQuantity(),
                product.getReorderLevel(),
                product.isLowStock() ? "Low Stock" : "In Stock",
                product.getProfitMargin()
            );
        }
        
        AlertUtil.showInfo("Export Successful", 
            "Successfully exported " + productsToExport.size() + " products to:\n" + file.getAbsolutePath());
        
    } catch (IOException e) {
        AlertUtil.showError("Export Failed", "Error exporting to CSV: " + e.getMessage());
        e.printStackTrace();
    }
}

/**
 * Export products to PDF file
 */
private void exportToPDF(File file) {
    try {
        PdfWriter writer = new PdfWriter(file.getAbsolutePath());
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf);
        
        // Add title
        Paragraph title = new Paragraph("Products Export")
            .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER)
            .setFontSize(20)
            .setBold();
        document.add(title);
        
        // Add timestamp
        Paragraph timestamp = new Paragraph("Generated: " + 
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
            .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER)
            .setFontSize(10);
        document.add(timestamp);
        
        document.add(new Paragraph(" ")); // Spacing
        
        // Add summary
        ObservableList<Product> products = productTable.getItems();
        long lowStockCount = products.stream().filter(Product::isLowStock).count();
        BigDecimal totalValue = products.stream()
            .map(p -> p.getPrice().multiply(BigDecimal.valueOf(p.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        document.add(new Paragraph("Summary:"));
        document.add(new Paragraph("  Total Products: " + products.size()));
        document.add(new Paragraph("  Low Stock Items: " + lowStockCount));
        document.add(new Paragraph("  Total Inventory Value: $" + String.format("%.2f", totalValue)));
        
        document.add(new Paragraph(" ")); // Spacing
        
        // Create table
        Table table = new Table(com.itextpdf.layout.properties.UnitValue.createPercentArray(new float[]{1, 3, 2, 2, 2, 2, 2}));
        table.setWidth(com.itextpdf.layout.properties.UnitValue.createPercentValue(100));
        
        // Add headers
        table.addHeaderCell(new Cell().add(new Paragraph("ID").setBold()));
        table.addHeaderCell(new Cell().add(new Paragraph("Name").setBold()));
        table.addHeaderCell(new Cell().add(new Paragraph("SKU").setBold()));
        table.addHeaderCell(new Cell().add(new Paragraph("Category").setBold()));
        table.addHeaderCell(new Cell().add(new Paragraph("Price").setBold()));
        table.addHeaderCell(new Cell().add(new Paragraph("Quantity").setBold()));
        table.addHeaderCell(new Cell().add(new Paragraph("Status").setBold()));
        
        // Add product data
        for (Product product : products) {
            table.addCell(new Cell().add(new Paragraph(String.valueOf(product.getId()))));
            table.addCell(new Cell().add(new Paragraph(product.getName())));
            table.addCell(new Cell().add(new Paragraph(product.getSku())));
            table.addCell(new Cell().add(new Paragraph(product.getCategory() != null ? product.getCategory() : "-")));
            table.addCell(new Cell().add(new Paragraph("$" + String.format("%.2f", product.getPrice()))));
            table.addCell(new Cell().add(new Paragraph(String.valueOf(product.getQuantity()))));
            table.addCell(new Cell().add(new Paragraph(product.isLowStock() ? "Low Stock" : "In Stock")));
        }
        
        document.add(table);
        document.close();
        
        AlertUtil.showInfo("Export Successful", 
            "Successfully exported " + products.size() + " products to:\n" + file.getAbsolutePath());
        
    } catch (FileNotFoundException e) {
        AlertUtil.showError("Export Failed", "Error exporting to PDF: " + e.getMessage());
        e.printStackTrace();
    }
}

/**
 * Escape special characters for CSV
 */
private String escapeCSV(String value) {
    if (value == null) return "";
    if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
        value = value.replace("\"", "\"\"");
        return "\"" + value + "\"";
    }
    return value;
}
@FXML
private void handleBackToDashboard() {
    try {
        javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/Dashboard.fxml"));
        javafx.scene.Parent root = loader.load();
        javafx.stage.Stage stage = (javafx.stage.Stage) nameField.getScene().getWindow();
        stage.setTitle("Inventory & Sales Management - Dashboard");
        stage.setScene(new javafx.scene.Scene(root));
        stage.show();
    } catch (Exception e) {
        e.printStackTrace();
        AlertUtil.showError("Navigation Error", "Could not return to dashboard: " + e.getMessage());
    }
}

}