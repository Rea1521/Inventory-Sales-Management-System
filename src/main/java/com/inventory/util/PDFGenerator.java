package com.inventory.util;

import com.inventory.model.Product;
import com.inventory.model.Sale;
import com.inventory.model.SaleItem;
import java.io.FileNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * PDF Generator 
 * 
 */
public class PDFGenerator {
    
    public void generateInventoryReport(List<Product> products, String filePath) {
        System.out.println("=== INVENTORY REPORT ===");
        System.out.println("Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        System.out.println("File would be saved to: " + filePath);
        System.out.println("\nSUMMARY:");
        System.out.println("  Total Products: " + products.size());
        System.out.println("  Low Stock Items: " + products.stream().filter(Product::isLowStock).count());
        System.out.println("  Total Quantity: " + products.stream().mapToInt(Product::getQuantity).sum());
        
        BigDecimal totalValue = products.stream()
            .map(p -> p.getPrice().multiply(BigDecimal.valueOf(p.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        System.out.println("  Total Inventory Value: $" + totalValue);
        
        System.out.println("\nPRODUCTS:");
        for (Product p : products) {
            System.out.printf("  %d | %s | %s | $%.2f | %d | %s%n",
                p.getId(), p.getName(), p.getSku(), p.getPrice(), 
                p.getQuantity(), p.isLowStock() ? "LOW STOCK" : "OK");
        }
        System.out.println("========================\n");
    }
    
    public void generateSalesReport(List<Sale> sales, LocalDateTime startDate, 
                                     LocalDateTime endDate, String filePath) {
        System.out.println("=== SALES REPORT ===");
        System.out.println("Period: " + startDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + 
                          " to " + endDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        System.out.println("File would be saved to: " + filePath);
        
        BigDecimal totalRevenue = sales.stream()
            .map(Sale::getTotalAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
            
        System.out.println("\nSUMMARY:");
        System.out.println("  Total Revenue: $" + totalRevenue);
        System.out.println("  Total Transactions: " + sales.size());
        if (sales.size() > 0) {
            BigDecimal avg = totalRevenue.divide(BigDecimal.valueOf(sales.size()), 2, BigDecimal.ROUND_HALF_UP);
            System.out.println("  Average Transaction: $" + avg);
        }
        
        System.out.println("\nTRANSACTIONS:");
        for (Sale s : sales) {
            System.out.printf("  %s | %s | %s | $%.2f | %s%n",
                s.getInvoiceNumber(), s.getSaleDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")),
                s.getCustomerName(), s.getTotalAmount(), s.getPaymentMethod());
        }
        System.out.println("===================\n");
    }
    
    public void generateInvoice(Sale sale, String filePath) {
        System.out.println("=== INVOICE ===");
        System.out.println("Invoice #: " + sale.getInvoiceNumber());
        System.out.println("Date: " + sale.getSaleDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        System.out.println("Customer: " + sale.getCustomerName());
        System.out.println("Email: " + sale.getCustomerEmail());
        System.out.println("\nITEMS:");
        
        for (SaleItem item : sale.getItems()) {
            System.out.printf("  Product %d | %d x $%.2f = $%.2f%n",
                item.getProductId(), item.getQuantity(), 
                item.getUnitPrice(), item.getTotalPrice());
        }
        
        System.out.println("\nTOTAL: $" + sale.getTotalAmount());
        System.out.println("Payment Method: " + sale.getPaymentMethod());
        System.out.println("Thank you for your business!");
        System.out.println("===============\n");
    }
}