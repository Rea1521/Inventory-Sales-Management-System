package com.inventory.service;

import com.inventory.dao.ProductDAO;
import com.inventory.dao.SaleDAO;
import com.inventory.model.Product;
import com.inventory.model.Sale;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import com.inventory.model.SaleItem;
import java.util.stream.Collectors;

public class ReportService {
    
    private SaleDAO saleDAO;
    private ProductDAO productDAO;
    
    public ReportService() {
        this.saleDAO = new SaleDAO();
        this.productDAO = new ProductDAO();
    }
    
    public Map<LocalDate, BigDecimal> getDailySales(LocalDate startDate, LocalDate endDate) {
        Map<LocalDate, BigDecimal> dailySales = new LinkedHashMap<>();
        
        List<Sale> sales = saleDAO.getAllSales();
        
        // Initialize all dates in range
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            dailySales.put(current, BigDecimal.ZERO);
            current = current.plusDays(1);
        }
        
        // Aggregate sales by date
        for (Sale sale : sales) {
            LocalDate saleDate = sale.getSaleDate().toLocalDate();
            if (!saleDate.isBefore(startDate) && !saleDate.isAfter(endDate)) {
                BigDecimal currentAmount = dailySales.get(saleDate);
                dailySales.put(saleDate, currentAmount.add(sale.getTotalAmount()));
            }
        }
        
        return dailySales;
    }
    
    public Map<String, BigDecimal> getSalesByCategory(LocalDate startDate, LocalDate endDate) {
        Map<String, BigDecimal> categorySales = new HashMap<>();
        
        List<Sale> sales = saleDAO.getAllSales();
        Map<Integer, Product> productMap = productDAO.getAllProducts().stream()
            .collect(Collectors.toMap(Product::getId, p -> p));
        
        for (Sale sale : sales) {
            LocalDate saleDate = sale.getSaleDate().toLocalDate();
            if (saleDate.isBefore(startDate) || saleDate.isAfter(endDate)) {
                continue;
            }
            
            sale.getItems().forEach(item -> {
                Product product = productMap.get(item.getProductId());
                if (product != null && product.getCategory() != null) {
                    String category = product.getCategory();
                    categorySales.merge(category, item.getTotalPrice(), BigDecimal::add);
                }
            });
        }
        
        return categorySales;
    }
    
    public List<Product> getTopSellingProducts(int limit, LocalDate startDate, LocalDate endDate) {
        Map<Integer, Integer> productSales = new HashMap<>();
        
        List<Sale> sales = saleDAO.getAllSales();
        
        for (Sale sale : sales) {
            LocalDate saleDate = sale.getSaleDate().toLocalDate();
            if (saleDate.isBefore(startDate) || saleDate.isAfter(endDate)) {
                continue;
            }
            
            sale.getItems().forEach(item -> {
                productSales.merge(item.getProductId(), item.getQuantity(), Integer::sum);
            });
        }
        
        return productSales.entrySet().stream()
            .sorted(Map.Entry.<Integer, Integer>comparingByValue().reversed())
            .limit(limit)
            .map(entry -> productDAO.getProductById(entry.getKey()))
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }
    
    public ProfitLossReport calculateProfitLoss(LocalDate startDate, LocalDate endDate) {
        ProfitLossReport report = new ProfitLossReport();
        
        List<Sale> sales = saleDAO.getAllSales();
        Map<Integer, Product> productMap = productDAO.getAllProducts().stream()
            .collect(Collectors.toMap(Product::getId, p -> p));
        
        for (Sale sale : sales) {
            LocalDate saleDate = sale.getSaleDate().toLocalDate();
            if (saleDate.isBefore(startDate) || saleDate.isAfter(endDate)) {
                continue;
            }
            
            report.totalRevenue = report.totalRevenue.add(sale.getTotalAmount());
            
            for (SaleItem item : sale.getItems()) {
                Product product = productMap.get(item.getProductId());
                if (product != null) {
                    BigDecimal itemCost = product.getCost().multiply(BigDecimal.valueOf(item.getQuantity()));
                    report.totalCost = report.totalCost.add(itemCost);
                }
            }
        }
        
        report.grossProfit = report.totalRevenue.subtract(report.totalCost);
        report.profitMargin = report.totalRevenue.compareTo(BigDecimal.ZERO) > 0 ?
            report.grossProfit.divide(report.totalRevenue, 4, BigDecimal.ROUND_HALF_UP)
                .multiply(BigDecimal.valueOf(100)) : BigDecimal.ZERO;
        
        return report;
    }
    
    public static class ProfitLossReport {
        private BigDecimal totalRevenue = BigDecimal.ZERO;
        private BigDecimal totalCost = BigDecimal.ZERO;
        private BigDecimal grossProfit = BigDecimal.ZERO;
        private BigDecimal profitMargin = BigDecimal.ZERO;
        
        public BigDecimal getTotalRevenue() { return totalRevenue; }
        public BigDecimal getTotalCost() { return totalCost; }
        public BigDecimal getGrossProfit() { return grossProfit; }
        public BigDecimal getProfitMargin() { return profitMargin; }
    }
}
