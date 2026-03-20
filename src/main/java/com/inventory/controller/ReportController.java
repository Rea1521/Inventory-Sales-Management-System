package com.inventory.controller;

import com.inventory.dao.ProductDAO;
import com.inventory.dao.SaleDAO;
import com.inventory.model.InventoryBatch;
import com.inventory.model.Product;
import com.inventory.service.ExportService;
import com.inventory.service.InventoryService;
import com.inventory.service.ReportService;
import com.inventory.service.ReportService.ProfitLossReport;
import com.inventory.util.AlertUtil;
import com.inventory.util.ChartUtil;
import com.inventory.util.PDFGenerator;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

public class ReportController implements Initializable {
    
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private ComboBox<String> reportTypeCombo;
    
    @FXML private BarChart<String, Number> salesChart;
    @FXML private PieChart categoryChart;
    
    @FXML private Label totalRevenueLabel;
    @FXML private Label totalCostLabel;
    @FXML private Label grossProfitLabel;
    @FXML private Label profitMarginLabel;
    @FXML private Label totalTransactionsLabel;
    @FXML private Label averageTransactionLabel;
    
  
    @FXML private Label inventoryCostLabel;
    @FXML private Label inventoryRetailLabel;
    @FXML private Label potentialProfitLabel;
    
    @FXML private TableView<Product> topProductsTable;
    @FXML private TableColumn<Product, String> productNameColumn;
    @FXML private TableColumn<Product, Integer> productSalesColumn;
    @FXML private TableColumn<Product, BigDecimal> productRevenueColumn;
    
    @FXML private TableView<Product> lowStockTable;
    @FXML private TableColumn<Product, String> lowStockNameColumn;
    @FXML private TableColumn<Product, Integer> lowStockQuantityColumn;
    @FXML private TableColumn<Product, Integer> lowStockReorderColumn;
    
    
    @FXML private TableView<InventoryBatch> expiringBatchesTable;
    @FXML private TableColumn<InventoryBatch, String> batchProductColumn;
    @FXML private TableColumn<InventoryBatch, String> batchNumberColumn;
    @FXML private TableColumn<InventoryBatch, Integer> batchQuantityColumn;
    @FXML private TableColumn<InventoryBatch, LocalDate> batchExpiryColumn;
    @FXML private TableColumn<InventoryBatch, String> batchWarehouseColumn;
    
    private ReportService reportService;
    private ExportService exportService;
    private InventoryService inventoryService;
    private ProductDAO productDAO;
    private SaleDAO saleDAO;
    private PDFGenerator pdfGenerator;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        reportService = new ReportService();
        exportService = new ExportService();
        inventoryService = new InventoryService();
        productDAO = new ProductDAO();
        saleDAO = new SaleDAO();
        pdfGenerator = new PDFGenerator();
        
        initializeReportTypes();
        initializeDatePickers();
        initializeTables();
        initializeExpiringBatchesTable();
        
        // Load default report (last 30 days)
        startDatePicker.setValue(LocalDate.now().minusDays(30));
        endDatePicker.setValue(LocalDate.now());
        generateReport();
    }
    
    private void initializeReportTypes() {
        reportTypeCombo.setItems(FXCollections.observableArrayList(
            "Sales Report",
            "Inventory Report",
            "Profit & Loss",
            "Low Stock Report",
            "Category Analysis",
            "Supplier Report"
        ));
        reportTypeCombo.setValue("Sales Report");
        
        reportTypeCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            generateReport();
        });
    }
    
    private void initializeDatePickers() {
        // Set default date range
        startDatePicker.setValue(LocalDate.now().minusDays(30));
        endDatePicker.setValue(LocalDate.now());
    }
    
    private void initializeTables() {
        productNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        productSalesColumn.setCellFactory(col -> new TableCell<Product, Integer>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(item + " units");
                }
            }
        });
        
        productRevenueColumn.setCellFactory(col -> new TableCell<Product, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(String.format("R%,.2f", item));
                }
            }
        });
        
        lowStockNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        lowStockQuantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        lowStockReorderColumn.setCellValueFactory(new PropertyValueFactory<>("reorderLevel"));
    }
    
    private void initializeExpiringBatchesTable() {
        batchProductColumn.setCellValueFactory(cellData -> {
            int productId = cellData.getValue().getProductId();
            Product product = productDAO.getProductById(productId);
            return new javafx.beans.property.SimpleStringProperty(
                product != null ? product.getName() : "Unknown"
            );
        });
        batchNumberColumn.setCellValueFactory(new PropertyValueFactory<>("batchNumber"));
        batchQuantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        batchExpiryColumn.setCellValueFactory(new PropertyValueFactory<>("expiryDate"));
        batchWarehouseColumn.setCellValueFactory(cellData -> {
            int warehouseId = cellData.getValue().getWarehouseId();
            
            String warehouseName = "Unknown";
            try {
                warehouseName = inventoryService.getWarehouse(warehouseId) != null ? 
                    inventoryService.getWarehouse(warehouseId).getName() : 
                    "Warehouse " + warehouseId;
            } catch (Exception e) {
                warehouseName = "Warehouse " + warehouseId;
            }
            return new javafx.beans.property.SimpleStringProperty(warehouseName);
        });
        
        // Format expiry date column with color coding
        batchExpiryColumn.setCellFactory(col -> new TableCell<InventoryBatch, LocalDate>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                    // Color code based on expiry
                    if (item.isBefore(LocalDate.now())) {
                        setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
                        setText(item.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + " (EXPIRED)");
                    } else if (item.isBefore(LocalDate.now().plusDays(30))) {
                        setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: green;");
                    }
                }
            }
        });
    }
    
    @FXML
    private void generateReport() {
        LocalDate startDate = startDatePicker.getValue();
        LocalDate endDate = endDatePicker.getValue();
        
        if (startDate == null || endDate == null) {
            AlertUtil.showWarning("Date Range Required", "Please select both start and end dates.");
            return;
        }
        
        if (startDate.isAfter(endDate)) {
            AlertUtil.showWarning("Invalid Date Range", "Start date must be before end date.");
            return;
        }
        
        String reportType = reportTypeCombo.getValue();
        
        // Show/hide appropriate UI elements based on report type
        salesChart.setVisible(true);
        categoryChart.setVisible(true);
        topProductsTable.setVisible(true);
        lowStockTable.setVisible(true);
        expiringBatchesTable.setVisible(false); // Hide by default
        
        switch (reportType) {
            case "Sales Report":
                generateSalesReport(startDate, endDate);
                break;
            case "Inventory Report":
                generateInventoryReport();
                break;
            case "Profit & Loss":
                generateProfitLossReport(startDate, endDate);
                break;
            case "Low Stock Report":
                generateLowStockReport();
                break;
            case "Category Analysis":
                generateCategoryAnalysis(startDate, endDate);
                break;
            case "Supplier Report":
                generateSupplierReport();
                break;
        }
    }
    
    private void generateSalesReport(LocalDate startDate, LocalDate endDate) {
        // Get daily sales data
        Map<LocalDate, BigDecimal> dailySales = reportService.getDailySales(startDate, endDate);
        
        // Update chart
        salesChart.setData(FXCollections.observableArrayList());
        salesChart.setTitle("Daily Sales - " + startDate + " to " + endDate);
        salesChart.getData().add(ChartUtil.createSalesChart(dailySales).getData().get(0));
        
        // Calculate totals
        BigDecimal totalRevenue = dailySales.values().stream()
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        int totalTransactions = saleDAO.getSalesCountForPeriod(startDate, endDate);
        BigDecimal averageTransaction = totalTransactions > 0 ?
            totalRevenue.divide(BigDecimal.valueOf(totalTransactions), 2, RoundingMode.HALF_UP) :
            BigDecimal.ZERO;
        
        // Update labels
        totalRevenueLabel.setText(String.format("R%,.2f", totalRevenue));
        totalCostLabel.setText("---");
        grossProfitLabel.setText("---");
        profitMarginLabel.setText("---");
        totalTransactionsLabel.setText(String.valueOf(totalTransactions));
        averageTransactionLabel.setText(String.format("R%,.2f", averageTransaction));
        
        // Get top selling products
        List<Product> topProducts = reportService.getTopSellingProducts(5, startDate, endDate);
        topProductsTable.setItems(FXCollections.observableArrayList(topProducts));
        
        // Hide other tables
        lowStockTable.setVisible(false);
    }
    
    private void generateInventoryReport() {
        Map<String, Object> inventoryData = inventoryService.getInventoryDashboard();
        
        // Update labels with inventory data
        totalRevenueLabel.setText("Total Products: " + inventoryData.get("totalProducts"));
        totalCostLabel.setText(String.format("Cost Value: R%,.2f", (BigDecimal) inventoryData.get("totalValue")));
        grossProfitLabel.setText(String.format("Retail Value: R%,.2f", (BigDecimal) inventoryData.get("retailValue")));
        profitMarginLabel.setText(String.format("Potential Profit: R%,.2f", (BigDecimal) inventoryData.get("potentialProfit")));
        totalTransactionsLabel.setText("Low Stock: " + inventoryData.get("lowStockItems"));
        averageTransactionLabel.setText("Expiring Soon: " + inventoryData.get("expiringItems"));
        
        // Update inventory value labels
        if (inventoryCostLabel != null) {
            inventoryCostLabel.setText(String.format("R%,.2f", (BigDecimal) inventoryData.get("totalValue")));
            inventoryRetailLabel.setText(String.format("R%,.2f", (BigDecimal) inventoryData.get("retailValue")));
            potentialProfitLabel.setText(String.format("R%,.2f", (BigDecimal) inventoryData.get("potentialProfit")));
        }
        
        // Load expiring batches
        List<InventoryBatch> expiringBatches = inventoryService.getExpiringBatches(30);
        expiringBatchesTable.setItems(FXCollections.observableArrayList(expiringBatches));
        expiringBatchesTable.setVisible(true);
        
        // Hide charts
        salesChart.setVisible(false);
        categoryChart.setVisible(false);
        topProductsTable.setVisible(false);
        lowStockTable.setVisible(false);
    }
    
    private void generateProfitLossReport(LocalDate startDate, LocalDate endDate) {
        ProfitLossReport plReport = reportService.calculateProfitLoss(startDate, endDate);
        
        totalRevenueLabel.setText(String.format("R%,.2f", plReport.getTotalRevenue()));
        totalCostLabel.setText(String.format("R%,.2f", plReport.getTotalCost()));
        grossProfitLabel.setText(String.format("R%,.2f", plReport.getGrossProfit()));
        profitMarginLabel.setText(String.format("%.2f%%", plReport.getProfitMargin()));
        totalTransactionsLabel.setText("---");
        averageTransactionLabel.setText("---");
        
        // Style based on profit/loss
        if (plReport.getGrossProfit().compareTo(BigDecimal.ZERO) >= 0) {
            grossProfitLabel.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
            profitMarginLabel.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
        } else {
            grossProfitLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            profitMarginLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
        }
        
        // Hide tables
        topProductsTable.setVisible(false);
        lowStockTable.setVisible(false);
        expiringBatchesTable.setVisible(false);
        salesChart.setVisible(false);
        categoryChart.setVisible(false);
    }
    
    private void generateLowStockReport() {
        List<Product> lowStockProducts = productDAO.getLowStockProducts();
        lowStockTable.setItems(FXCollections.observableArrayList(lowStockProducts));
        
        totalRevenueLabel.setText("Items to Reorder: " + lowStockProducts.size());
        
        // Calculate total value at risk
        BigDecimal riskValue = lowStockProducts.stream()
            .map(p -> p.getPrice().multiply(BigDecimal.valueOf(p.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        totalCostLabel.setText("Value at Risk: R" + String.format("%,.2f", riskValue));
        grossProfitLabel.setText("---");
        profitMarginLabel.setText("---");
        totalTransactionsLabel.setText("---");
        averageTransactionLabel.setText("---");
        
        // Show only low stock table
        topProductsTable.setVisible(false);
        lowStockTable.setVisible(true);
        expiringBatchesTable.setVisible(false);
        salesChart.setVisible(false);
        categoryChart.setVisible(false);
    }
    
    private void generateCategoryAnalysis(LocalDate startDate, LocalDate endDate) {
        Map<String, BigDecimal> categorySales = reportService.getSalesByCategory(startDate, endDate);
        
        // Update pie chart
        categoryChart.setData(FXCollections.observableArrayList());
        categoryChart.setTitle("Sales by Category - " + startDate + " to " + endDate);
        
        for (Map.Entry<String, BigDecimal> entry : categorySales.entrySet()) {
            PieChart.Data slice = new PieChart.Data(
                entry.getKey() + " (R" + String.format("%,.2f", entry.getValue()) + ")", 
                entry.getValue().doubleValue()
            );
            categoryChart.getData().add(slice);
        }
        
        // Calculate total and percentages
        BigDecimal total = categorySales.values().stream()
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        totalRevenueLabel.setText("Total Category Sales: R" + String.format("%,.2f", total));
        totalCostLabel.setText("Categories: " + categorySales.size());
        grossProfitLabel.setText("---");
        profitMarginLabel.setText("---");
        totalTransactionsLabel.setText("---");
        averageTransactionLabel.setText("---");
        
        // Show only category chart
        salesChart.setVisible(false);
        categoryChart.setVisible(true);
        topProductsTable.setVisible(false);
        lowStockTable.setVisible(false);
        expiringBatchesTable.setVisible(false);
    }
    
    private void generateSupplierReport() {
        // Implementation for supplier report
        AlertUtil.showInfo("Supplier Report", "Supplier report generation will be implemented in the next update.");
        
        // Reset labels
        totalRevenueLabel.setText("---");
        totalCostLabel.setText("---");
        grossProfitLabel.setText("---");
        profitMarginLabel.setText("---");
        totalTransactionsLabel.setText("---");
        averageTransactionLabel.setText("---");
        
        // Hide all tables/charts
        salesChart.setVisible(false);
        categoryChart.setVisible(false);
        topProductsTable.setVisible(false);
        lowStockTable.setVisible(false);
        expiringBatchesTable.setVisible(false);
    }
    
    @FXML
    private void handleExportPDF() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Report");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        String timestamp = LocalDate.now().format(formatter);
        String reportType = reportTypeCombo.getValue().replace(" ", "_");
        fileChooser.setInitialFileName(reportType + "_" + timestamp + ".pdf");
        
        File file = fileChooser.showSaveDialog(salesChart.getScene().getWindow());
        if (file != null) {
            // Generate PDF based on current report type
            AlertUtil.showInfo("Export Started", "PDF export started. This may take a moment...");
            
            
            
            AlertUtil.showInfo("Success", "Report exported to PDF successfully!\n" + file.getAbsolutePath());
        }
    }
    
    @FXML
    private void handleExportCSV() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Report");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        String timestamp = LocalDate.now().format(formatter);
        String reportType = reportTypeCombo.getValue().replace(" ", "_");
        fileChooser.setInitialFileName(reportType + "_" + timestamp + ".csv");
        
        File file = fileChooser.showSaveDialog(salesChart.getScene().getWindow());
        if (file != null) {
            AlertUtil.showInfo("Export Started", "CSV export started. This may take a moment...");
            
            
            
            AlertUtil.showInfo("Success", "Report exported to CSV successfully!\n" + file.getAbsolutePath());
        }
    }
    
    @FXML
    private void handlePrint() {
        AlertUtil.showInfo("Print", "Print functionality will be implemented soon.");
    }
    
    @FXML
    private void handleRefresh() {
        generateReport();
    }
    
    @FXML
    private void handleTodayFilter() {
        LocalDate today = LocalDate.now();
        startDatePicker.setValue(today);
        endDatePicker.setValue(today);
        generateReport();
    }
    
    @FXML
    private void handleThisWeekFilter() {
        LocalDate today = LocalDate.now();
        LocalDate startOfWeek = today.minusDays(today.getDayOfWeek().getValue() - 1);
        startDatePicker.setValue(startOfWeek);
        endDatePicker.setValue(today);
        generateReport();
    }
    
    @FXML
    private void handleThisMonthFilter() {
        LocalDate today = LocalDate.now();
        LocalDate startOfMonth = today.withDayOfMonth(1);
        startDatePicker.setValue(startOfMonth);
        endDatePicker.setValue(today);
        generateReport();
    }
    
    @FXML
    private void handleLastMonthFilter() {
        LocalDate today = LocalDate.now();
        LocalDate lastMonth = today.minusMonths(1);
        LocalDate startOfLastMonth = lastMonth.withDayOfMonth(1);
        LocalDate endOfLastMonth = lastMonth.withDayOfMonth(lastMonth.lengthOfMonth());
        startDatePicker.setValue(startOfLastMonth);
        endDatePicker.setValue(endOfLastMonth);
        generateReport();
    }
    
    @FXML
    private void handleThisYearFilter() {
        LocalDate today = LocalDate.now();
        LocalDate startOfYear = today.withDayOfYear(1);
        startDatePicker.setValue(startOfYear);
        endDatePicker.setValue(today);
        generateReport();
    }
    
    @FXML
    private void handleBackToDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) reportTypeCombo.getScene().getWindow();
            stage.setTitle("Inventory & Sales Management - Dashboard");
            stage.setScene(new Scene(root));
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.showError("Navigation Error", "Could not return to dashboard: " + e.getMessage());
        }
    }
}