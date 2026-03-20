package com.inventory.util;

import com.inventory.model.Product;
import com.inventory.model.Sale;
import com.inventory.model.SaleItem;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

public class CSVExporter {
    
    public void exportProducts(List<Product> products, String filePath) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filePath))) {
            // Write header
            writer.println("ID,Name,SKU,Category,Price,Cost,Quantity,Reorder Level,Status");
            
            // Write data
            for (Product product : products) {
                writer.println(String.format("%d,%s,%s,%s,%.2f,%.2f,%d,%d,%s",
                    product.getId(),
                    escapeCSV(product.getName()),
                    escapeCSV(product.getSku()),
                    escapeCSV(product.getCategory()),
                    product.getPrice(),
                    product.getCost(),
                    product.getQuantity(),
                    product.getReorderLevel(),
                    product.isLowStock() ? "Low Stock" : "In Stock"
                ));
            }
            
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    public void exportSales(List<Sale> sales, String filePath) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filePath))) {
            // Write header
            writer.println("Invoice #,Date,Customer,Email,Total,Payment Method");
            
            // Write data
            for (Sale sale : sales) {
                writer.println(String.format("%s,%s,%s,%s,%.2f,%s",
                    escapeCSV(sale.getInvoiceNumber()),
                    sale.getSaleDate(),
                    escapeCSV(sale.getCustomerName()),
                    escapeCSV(sale.getCustomerEmail()),
                    sale.getTotalAmount(),
                    escapeCSV(sale.getPaymentMethod())
                ));
            }
            
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    public void exportSaleItems(Sale sale, String filePath) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filePath))) {
            // Write header
            writer.println("Invoice #,Product ID,Quantity,Unit Price,Total");
            
            // Write data
            for (SaleItem item : sale.getItems()) {
                writer.println(String.format("%s,%d,%d,%.2f,%.2f",
                    escapeCSV(sale.getInvoiceNumber()),
                    item.getProductId(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getTotalPrice()
                ));
            }
            
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    private String escapeCSV(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            value = value.replace("\"", "\"\"");
            return "\"" + value + "\"";
        }
        return value;
    }
}