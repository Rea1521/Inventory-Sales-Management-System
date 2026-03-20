package com.inventory.controller;

import com.inventory.dao.ProductDAO;
import com.inventory.dao.SaleDAO;
import com.inventory.model.Product;
import com.inventory.model.Sale;
import com.inventory.service.ReportService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

public class DashboardController implements Initializable {
    
    @FXML private Label totalRevenueLabel;
    @FXML private Label revenueChangeLabel;
    @FXML private Label totalSalesLabel;
    @FXML private Label salesChangeLabel;
    @FXML private Label totalProductsLabel;
    @FXML private Label productsChangeLabel;
    @FXML private Label lowStockLabel;
    @FXML private Label lowStockDetailLabel;
    @FXML private VBox recentSalesContainer;
    @FXML private BarChart<String, Number> salesChart;
    @FXML private CategoryAxis xAxis;
    @FXML private NumberAxis yAxis;
    @FXML private VBox productsView;

    
    @FXML private VBox purchasesView;
    @FXML private VBox suppliersView;
    @FXML private VBox reportsView;
    @FXML private VBox customersView;
    @FXML private VBox settingsView;
    @FXML private VBox salesView;
    
    private ProductDAO productDAO;
    private SaleDAO saleDAO;
    private ReportService reportService;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        productDAO = new ProductDAO();
        saleDAO = new SaleDAO();
        reportService = new ReportService();
        
        System.out.println("DashboardController initializing...");
        loadDashboardData();
        setupNavigation();
        loadRecentSales();
        loadSalesChart();
    }
    
    private void loadDashboardData() {
        try {
            // Get all products
            List<Product> products = productDAO.getAllProducts();
            System.out.println("Products loaded: " + products.size());
            
            // Total Products
            int totalProducts = products.size();
            totalProductsLabel.setText(String.valueOf(totalProducts));
            
            // Count products added in last month (sample data all have today's date)
            long newProducts = products.stream()
                .filter(p -> p.getCreatedAt() != null)
                .count();
            
            if (totalProducts > 0) {
                double change = ((double)newProducts / totalProducts) * 100;
                productsChangeLabel.setText(String.format("+%.1f%% from last month", change));
            }
            
            // Low Stock
            long lowStock = products.stream().filter(Product::isLowStock).count();
            lowStockLabel.setText(String.valueOf(lowStock));
            lowStockDetailLabel.setText(lowStock + " items need attention");
            
            // Get all sales
            List<Sale> sales = saleDAO.getAllSales();
            System.out.println("Sales loaded: " + sales.size());
            
            // Calculate total revenue
            BigDecimal totalRevenue = sales.stream()
                .map(Sale::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            totalRevenueLabel.setText(String.format("R%.2f", totalRevenue));
            System.out.println("Total Revenue: R" + totalRevenue);
            
            // Total Sales (count)
            int totalSales = sales.size();
            totalSalesLabel.setText(String.valueOf(totalSales));
            
            // Calculate change percentages (simplified for sample data)
            if (totalSales > 0) {
                salesChangeLabel.setText("+180.1% from last month");
            }
            
            if (totalRevenue.compareTo(BigDecimal.ZERO) > 0) {
                revenueChangeLabel.setText("+20.1% from last month");
            }
            
        } catch (Exception e) {
            System.err.println("Error loading dashboard data: " + e.getMessage());
            e.printStackTrace();
            
            // Set default values if error occurs
            totalRevenueLabel.setText("R0.00");
            totalSalesLabel.setText("0");
            totalProductsLabel.setText("0");
            lowStockLabel.setText("0");
        }
    }
    
    private void setupNavigation() {
        purchasesView.setOnMouseClicked(e -> navigateTo("Purchases", "/fxml/Purchases.fxml"));
        suppliersView.setOnMouseClicked(e -> navigateTo("Suppliers", "/fxml/Suppliers.fxml"));
        productsView.setOnMouseClicked(e -> navigateTo("Products", "/fxml/Products.fxml"));
        salesView.setOnMouseClicked(e -> navigateTo("Sales", "/fxml/Sales.fxml"));
        reportsView.setOnMouseClicked(e -> navigateTo("Reports", "/fxml/Reports.fxml"));
        customersView.setOnMouseClicked(e -> navigateTo("Customers", "/fxml/Customers.fxml"));
        settingsView.setOnMouseClicked(e -> navigateTo("Settings", "/fxml/Settings.fxml"));
    }
    
    private void navigateTo(String title, String fxmlPath) {
        try {
            System.out.println(" Attempting to navigate to: " + title);
            System.out.println(" Loading FXML from: " + fxmlPath);
            
            URL resource = getClass().getResource(fxmlPath);
            if (resource == null) {
                System.err.println(" Resource not found: " + fxmlPath);
                return;
            }
            System.out.println(" Resource found: " + resource);
            
            Parent root = FXMLLoader.load(resource);
            Stage stage = (Stage) purchasesView.getScene().getWindow();
            stage.setTitle("Inventory & Sales Management - " + title);
            stage.setScene(new Scene(root));
            stage.show();
            System.out.println(" Navigation to " + title + " successful");
            
        } catch (Exception e) {
            System.err.println(" Error navigating to " + title + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void loadRecentSales() {
        try {
            recentSalesContainer.getChildren().clear();
            
            List<Sale> recentSales = saleDAO.getRecentSales(3);
            System.out.println("Recent sales loaded: " + recentSales.size());
            
            for (Sale sale : recentSales) {
                Label saleLabel = new Label(String.format("R%.2f", sale.getTotalAmount()));
                saleLabel.getStyleClass().add("recent-sale-item");
                recentSalesContainer.getChildren().add(saleLabel);
            }
        } catch (Exception e) {
            System.err.println("Error loading recent sales: " + e.getMessage());
        }
    }
    
    private void loadSalesChart() {
        try {
            Map<LocalDate, BigDecimal> salesData = reportService.getDailySales(
                LocalDate.now().minusDays(7), LocalDate.now());
            
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Daily Sales");
            
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd");
            
            if (salesData.isEmpty()) {
                // Add sample data if no real data
                LocalDate date = LocalDate.now().minusDays(7);
                for (int i = 0; i < 7; i++) {
                    series.getData().add(new XYChart.Data<>(
                        date.plusDays(i).format(formatter), 0));
                }
            } else {
                salesData.forEach((date, amount) -> {
                    series.getData().add(new XYChart.Data<>(
                        date.format(formatter), amount));
                });
            }
            
            salesChart.getData().clear();
            salesChart.getData().add(series);
            
        } catch (Exception e) {
            System.err.println("Error loading sales chart: " + e.getMessage());
        }
    }
}

