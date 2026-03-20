package com.inventory.controller;

import com.inventory.dao.ProductDAO;
import com.inventory.dao.SaleDAO;
import com.inventory.model.Product;
import com.inventory.model.Sale;
import com.inventory.model.SaleItem;
import com.inventory.util.AlertUtil;
import com.inventory.util.PDFGenerator;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.util.stream.Collectors;

import java.io.File;
import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.IOException;
import java.time.LocalDate;

public class SalesController implements Initializable {
    
    @FXML private TableView<Sale> salesTable;
    @FXML private TableColumn<Sale, String> invoiceColumn;
    @FXML private TableColumn<Sale, LocalDateTime> dateColumn;
    @FXML private TableColumn<Sale, String> customerColumn;
    @FXML private TableColumn<Sale, BigDecimal> amountColumn;
    @FXML private TableColumn<Sale, String> paymentColumn;
    
    @FXML private TableView<SaleItem> cartTable;
    @FXML private TableColumn<SaleItem, String> productColumn;
    @FXML private TableColumn<SaleItem, Integer> quantityColumn;
    @FXML private TableColumn<SaleItem, BigDecimal> priceColumn;
    @FXML private TableColumn<SaleItem, BigDecimal> totalColumn;
    
    @FXML private ComboBox<Product> productCombo;
    @FXML private TextField quantityField;
    @FXML private TextField customerNameField;
    @FXML private TextField customerEmailField;
    @FXML private ComboBox<String> paymentMethodCombo;
    @FXML private Label totalAmountLabel;
    @FXML private Label invoiceNumberLabel;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private TextField searchField;
    
    private SaleDAO saleDAO;
    private ProductDAO productDAO;
    private PDFGenerator pdfGenerator;
    private ObservableList<Sale> saleList;
    private ObservableList<SaleItem> cart;
    private Sale currentSale;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        saleDAO = new SaleDAO();
        productDAO = new ProductDAO();
        pdfGenerator = new PDFGenerator();
        cart = FXCollections.observableArrayList();
        
        initializeTables();
        loadSales();
        loadProducts();
        setupSearch();
        generateInvoiceNumber();
        
        paymentMethodCombo.setItems(FXCollections.observableArrayList(
            "Cash", "Credit Card", "Debit Card", "Bank Transfer", "Mobile Payment"
        ));
    }
    
    private void initializeTables() {
        // Sales table
        invoiceColumn.setCellValueFactory(new PropertyValueFactory<>("invoiceNumber"));
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("saleDate"));
        customerColumn.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        amountColumn.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
        paymentColumn.setCellValueFactory(new PropertyValueFactory<>("paymentMethod"));
        
        // Cart table
        productColumn.setCellValueFactory(cellData -> {
            int productId = cellData.getValue().getProductId();
            Product product = productDAO.getProductById(productId);
            return new javafx.beans.property.SimpleStringProperty(
                product != null ? product.getName() : "Unknown"
            );
        });
        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("unitPrice"));
        totalColumn.setCellValueFactory(new PropertyValueFactory<>("totalPrice"));
        
        cartTable.setItems(cart);
        
        salesTable.getSelectionModel().selectedItemProperty().addListener(
            (obs, old, newSelection) -> {
                if (newSelection != null) {
                    viewSaleDetails(newSelection);
                }
            }
        );
    }
    
    private void loadSales() {
        saleList = FXCollections.observableArrayList(saleDAO.getAllSales());
        salesTable.setItems(saleList);
    }
    
    private void loadProducts() {
        List<Product> products = productDAO.getAllProducts()
            .stream()
            .filter(p -> p.getQuantity() > 0)
            .collect(Collectors.toList());  
        productCombo.setItems(FXCollections.observableArrayList(products));
        
        // Custom cell factory to show product name and stock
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
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getName());
                }
            }
        });
    }
        
    
    
    
    private void setupSearch() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.isEmpty()) {
                salesTable.setItems(saleList);
            } else {
                ObservableList<Sale> filtered = FXCollections.observableArrayList(
                    saleList.filtered(sale -> 
                        sale.getInvoiceNumber().toLowerCase().contains(newVal.toLowerCase()) ||
                        (sale.getCustomerName() != null && 
                         sale.getCustomerName().toLowerCase().contains(newVal.toLowerCase()))
                    )
                );
                salesTable.setItems(filtered);
            }
        });
    }
    
    private void generateInvoiceNumber() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        String invoiceNumber = "INV-" + LocalDateTime.now().format(formatter);
        invoiceNumberLabel.setText(invoiceNumber);
    }
    
    @FXML
    private void handleAddToCart() {
        Product selected = productCombo.getValue();
        if (selected == null) {
            AlertUtil.showWarning("No Product", "Please select a product.");
            return;
        }
        
        int quantity;
        try {
            quantity = Integer.parseInt(quantityField.getText());
            if (quantity <= 0) {
                AlertUtil.showWarning("Invalid Quantity", "Quantity must be positive.");
                return;
            }
            if (quantity > selected.getQuantity()) {
                AlertUtil.showWarning("Insufficient Stock", 
                    "Only " + selected.getQuantity() + " units available.");
                return;
            }
        } catch (NumberFormatException e) {
            AlertUtil.showWarning("Invalid Quantity", "Please enter a valid number.");
            return;
        }
        
        // Check if product already in cart
        Optional<SaleItem> existing = cart.stream()
            .filter(item -> item.getProductId() == selected.getId())
            .findFirst();
        
        if (existing.isPresent()) {
            SaleItem item = existing.get();
            int newQuantity = item.getQuantity() + quantity;
            if (newQuantity > selected.getQuantity()) {
                AlertUtil.showWarning("Insufficient Stock", 
                    "Cannot add more than available stock.");
                return;
            }
            item.setQuantity(newQuantity);
            item.setTotalPrice(item.getUnitPrice().multiply(BigDecimal.valueOf(newQuantity)));
        } else {
            SaleItem item = new SaleItem();
            item.setProductId(selected.getId());
            item.setQuantity(quantity);
            item.setUnitPrice(selected.getPrice());
            item.setTotalPrice(selected.getPrice().multiply(BigDecimal.valueOf(quantity)));
            cart.add(item);
        }
        
        cartTable.refresh();
        updateTotalAmount();
        clearProductSelection();
    }
    
    @FXML
    private void handleRemoveFromCart() {
        SaleItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            cart.remove(selected);
            updateTotalAmount();
        }
    }
    
    @FXML
    private void handleClearCart() {
        cart.clear();
        updateTotalAmount();
    }
    
    private void updateTotalAmount() {
        BigDecimal total = cart.stream()
            .map(SaleItem::getTotalPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        totalAmountLabel.setText(String.format("R%,.2f", total));
    }
    
    private void clearProductSelection() {
        productCombo.setValue(null);
        quantityField.clear();
    }
    
    @FXML
    private void handleProcessSale() {
        if (cart.isEmpty()) {
            AlertUtil.showWarning("Empty Cart", "Please add items to the cart.");
            return;
        }
        
        if (customerNameField.getText().isEmpty()) {
            AlertUtil.showWarning("Missing Information", "Please enter customer name.");
            return;
        }
        
        if (paymentMethodCombo.getValue() == null) {
            AlertUtil.showWarning("Missing Information", "Please select payment method.");
            return;
        }
        
        Sale sale = new Sale();
        sale.setCustomerName(customerNameField.getText());
        sale.setCustomerEmail(customerEmailField.getText());
        sale.setPaymentMethod(paymentMethodCombo.getValue());
       
String rawText = totalAmountLabel.getText();
String amountText = rawText.replaceAll("[^\\d,.]", "");  
// Handle different number formats
if (amountText.contains(",") && amountText.contains(".")) {
    
    if (amountText.indexOf('.') < amountText.lastIndexOf(',')) {
        
        amountText = amountText.replace(".", "").replace(",", ".");
    } else {
        
        amountText = amountText.replace(",", "");
    }
} else if (amountText.contains(",")) {
   
    amountText = amountText.replace(",", ".");
} else {
    
    amountText = amountText.replace(",", "");
}

System.out.println("Original amount: '" + rawText + "' -> Cleaned: '" + amountText + "'");
sale.setTotalAmount(new BigDecimal(amountText));
        sale.setTotalAmount(new BigDecimal(amountText));
        sale.setInvoiceNumber(invoiceNumberLabel.getText());
        sale.setItems(new ArrayList<>(cart));
        
        if (saleDAO.addSale(sale)) {
            AlertUtil.showInfo("Success", "Sale completed successfully!");
            
            // Generate invoice
            Optional<ButtonType> result = AlertUtil.showConfirmation(
                "Generate Invoice", "Would you like to generate an invoice?");
            
            if (result.isPresent() && result.get() == ButtonType.OK) {
                generateInvoice(sale);
            }
            
            // Reset for new sale
            handleNewSale();
            loadSales(); 
            loadProducts(); 
        } else {
            AlertUtil.showError("Error", "Failed to process sale.");
        }
    }
    
    @FXML
    private void handleNewSale() {
        cart.clear();
        customerNameField.clear();
        customerEmailField.clear();
        paymentMethodCombo.setValue(null);
        generateInvoiceNumber();
        updateTotalAmount();
    }
    
    private void viewSaleDetails(Sale sale) {
        // Populate cart with sale items
        cart.clear();
        cart.addAll(sale.getItems());
        
        customerNameField.setText(sale.getCustomerName());
        customerEmailField.setText(sale.getCustomerEmail());
        paymentMethodCombo.setValue(sale.getPaymentMethod());
        invoiceNumberLabel.setText(sale.getInvoiceNumber());
        updateTotalAmount();
        
        // Disable editing for viewing
        productCombo.setDisable(true);
        quantityField.setDisable(true);
        customerNameField.setDisable(true);
        customerEmailField.setDisable(true);
        paymentMethodCombo.setDisable(true);
    }
    
    @FXML
    private void handlePrintInvoice() {
        Sale selected = salesTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            generateInvoice(selected);
        } else {
            AlertUtil.showWarning("No Selection", "Please select a sale to print invoice.");
        }
    }
    
    private void generateInvoice(Sale sale) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Invoice");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        fileChooser.setInitialFileName("invoice_" + sale.getInvoiceNumber() + ".pdf");
        
        File file = fileChooser.showSaveDialog(salesTable.getScene().getWindow());
        if (file != null) {
            pdfGenerator.generateInvoice(sale, file.getAbsolutePath());
            AlertUtil.showInfo("Success", "Invoice generated successfully!");
        }
    }
    
    @FXML
    private void handleRefresh() {
        loadSales();
        loadProducts();
    }
    
    @FXML
private void handleFilterByDate() {
    // Validate date inputs
    if (startDatePicker.getValue() == null || endDatePicker.getValue() == null) {
        AlertUtil.showWarning("Date Range Required", "Please select both start and end dates.");
        return;
    }
    
    LocalDate startDate = startDatePicker.getValue();
    LocalDate endDate = endDatePicker.getValue();
    
    // Validate date range
    if (startDate.isAfter(endDate)) {
        AlertUtil.showWarning("Invalid Date Range", "Start date must be before end date.");
        return;
    }
    
    // Filter sales by date range
    ObservableList<Sale> filteredSales = FXCollections.observableArrayList();
    
    for (Sale sale : saleList) {
        LocalDate saleDate = sale.getSaleDate().toLocalDate();
        
        // Check if sale date is within range (inclusive)
        if ((saleDate.isEqual(startDate) || saleDate.isAfter(startDate)) &&
            (saleDate.isEqual(endDate) || saleDate.isBefore(endDate))) {
            filteredSales.add(sale);
        }
    }
    
    // Update table with filtered results
    salesTable.setItems(filteredSales);
    
    // Show summary of filter results
    String message = String.format("Found %d sales between %s and %s",
        filteredSales.size(),
        startDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")),
        endDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
    
    // Calculate total for the filtered period
    BigDecimal totalAmount = filteredSales.stream()
        .map(Sale::getTotalAmount)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
    
    message += String.format("\nTotal Revenue: R%.2f", totalAmount);
    
    AlertUtil.showInfo("Filter Results", message);
}

/**
 * Clear date filters and show all sales
 */
@FXML
private void handleClearFilter() {
    // Reset date pickers
    startDatePicker.setValue(null);
    endDatePicker.setValue(null);
    
    // Show all sales
    salesTable.setItems(saleList);
    
    AlertUtil.showInfo("Filter Cleared", "Showing all sales records.");
}

/**
 * Filter by today's sales
 */
@FXML
private void handleTodayFilter() {
    LocalDate today = LocalDate.now();
    startDatePicker.setValue(today);
    endDatePicker.setValue(today);
    handleFilterByDate();
}

/**
 * Filter by this week's sales
 */
@FXML
private void handleThisWeekFilter() {
    LocalDate today = LocalDate.now();
    LocalDate startOfWeek = today.minusDays(today.getDayOfWeek().getValue() - 1);
    startDatePicker.setValue(startOfWeek);
    endDatePicker.setValue(today);
    handleFilterByDate();
}

/**
 * Filter by this month's sales
 */
@FXML
private void handleThisMonthFilter() {
    LocalDate today = LocalDate.now();
    LocalDate startOfMonth = today.withDayOfMonth(1);
    startDatePicker.setValue(startOfMonth);
    endDatePicker.setValue(today);
    handleFilterByDate();
}

/**
 * Export filtered sales to CSV
 */
@FXML
private void handleExportFiltered() {
    ObservableList<Sale> currentDisplayedSales = salesTable.getItems();
    
    if (currentDisplayedSales.isEmpty()) {
        AlertUtil.showWarning("No Data", "No sales to export.");
        return;
    }
    
    FileChooser fileChooser = new FileChooser();
    fileChooser.setTitle("Export Filtered Sales");
    fileChooser.getExtensionFilters().add(
        new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
    
    String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
    String dateRange = "";
    if (startDatePicker.getValue() != null && endDatePicker.getValue() != null) {
        dateRange = String.format("_%s_to_%s",
            startDatePicker.getValue().format(DateTimeFormatter.ofPattern("yyyyMMdd")),
            endDatePicker.getValue().format(DateTimeFormatter.ofPattern("yyyyMMdd")));
    }
    fileChooser.setInitialFileName("sales_export" + dateRange + "_" + timestamp + ".csv");
    
    File file = fileChooser.showSaveDialog(salesTable.getScene().getWindow());
    if (file != null) {
        exportSalesToCSV(file, currentDisplayedSales);
    }
}

/**
 * Export sales data to CSV file
 */
private void exportSalesToCSV(File file, ObservableList<Sale> sales) {
    try (PrintWriter writer = new PrintWriter(new FileWriter(file))) {
        // Write header
        writer.println("Invoice Number,Date,Customer Name,Customer Email,Total Amount,Payment Method");
        
        // Write data
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (Sale sale : sales) {
            writer.printf("%s,%s,%s,%s,%.2f,%s%n",
                escapeCSV(sale.getInvoiceNumber()),
                sale.getSaleDate().format(dateFormatter),
                escapeCSV(sale.getCustomerName() != null ? sale.getCustomerName() : ""),
                escapeCSV(sale.getCustomerEmail() != null ? sale.getCustomerEmail() : ""),
                sale.getTotalAmount(),
                escapeCSV(sale.getPaymentMethod() != null ? sale.getPaymentMethod() : "")
            );
        }
        
        AlertUtil.showInfo("Export Successful",
            String.format("Successfully exported %d sales to:\n%s", sales.size(), file.getAbsolutePath()));
        
    } catch (IOException e) {
        AlertUtil.showError("Export Failed", "Error exporting to CSV: " + e.getMessage());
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
        javafx.stage.Stage stage = (javafx.stage.Stage) searchField.getScene().getWindow();
        stage.setTitle("Inventory & Sales Management - Dashboard");
        stage.setScene(new javafx.scene.Scene(root));
        stage.show();
    } catch (Exception e) {
        e.printStackTrace();
        AlertUtil.showError("Navigation Error", "Could not return to dashboard: " + e.getMessage());
    }
}
}



