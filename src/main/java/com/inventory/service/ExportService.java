package com.inventory.service;

import com.inventory.dao.ProductDAO;
import com.inventory.dao.SaleDAO;
import com.inventory.model.Product;
import com.inventory.model.Sale;
import com.inventory.util.CSVExporter;
import com.inventory.util.PDFGenerator;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ExportService {
    
    private ProductDAO productDAO;
    private SaleDAO saleDAO;
    private PDFGenerator pdfGenerator;
    private CSVExporter csvExporter;
    
    public ExportService() {
        this.productDAO = new ProductDAO();
        this.saleDAO = new SaleDAO();
        this.pdfGenerator = new PDFGenerator();
        this.csvExporter = new CSVExporter();
    }
    
    public void exportProductsToCSV(Stage stage) {
        List<Product> products = productDAO.getAllProducts();
        
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Products CSV");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        fileChooser.setInitialFileName("products_export.csv");
        
        File file = fileChooser.showSaveDialog(stage);
        if (file != null) {
            csvExporter.exportProducts(products, file.getAbsolutePath());
        }
    }
    
    public void exportSalesToCSV(Stage stage, LocalDateTime startDate, LocalDateTime endDate) {
        List<Sale> sales = saleDAO.getAllSales();
        
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Sales CSV");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        String timestamp = LocalDateTime.now().format(formatter);
        fileChooser.setInitialFileName("sales_export_" + timestamp + ".csv");
        
        File file = fileChooser.showSaveDialog(stage);
        if (file != null) {
            csvExporter.exportSales(sales, file.getAbsolutePath());
        }
    }
    
    public void generateInventoryReport(Stage stage) {
        List<Product> products = productDAO.getAllProducts();
        
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Inventory Report");
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("PDF Files", "*.pdf"),
            new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        String timestamp = LocalDateTime.now().format(formatter);
        fileChooser.setInitialFileName("inventory_report_" + timestamp);
        
        File file = fileChooser.showSaveDialog(stage);
        if (file != null) {
            String extension = getFileExtension(file.getName());
            if ("pdf".equalsIgnoreCase(extension)) {
                pdfGenerator.generateInventoryReport(products, file.getAbsolutePath());
            } else if ("csv".equalsIgnoreCase(extension)) {
                csvExporter.exportProducts(products, file.getAbsolutePath());
            }
        }
    }
    
    public void generateSalesReport(Stage stage, LocalDateTime startDate, LocalDateTime endDate) {
        List<Sale> sales = saleDAO.getAllSales();
        
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Sales Report");
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("PDF Files", "*.pdf"),
            new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        String timestamp = LocalDateTime.now().format(formatter);
        fileChooser.setInitialFileName("sales_report_" + timestamp);
        
        File file = fileChooser.showSaveDialog(stage);
        if (file != null) {
            String extension = getFileExtension(file.getName());
            if ("pdf".equalsIgnoreCase(extension)) {
                pdfGenerator.generateSalesReport(sales, startDate, endDate, file.getAbsolutePath());
            } else if ("csv".equalsIgnoreCase(extension)) {
                csvExporter.exportSales(sales, file.getAbsolutePath());
            }
        }
    }
    
    private String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex > 0) {
            return filename.substring(lastDotIndex + 1);
        }
        return "";
    }
}