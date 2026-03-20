package com.inventory.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class InventoryReport {
    private LocalDate reportDate;
    private int totalProducts;
    private int totalSuppliers;
    private int totalWarehouses;
    private BigDecimal totalInventoryValue;
    private BigDecimal totalRetailValue;
    private BigDecimal potentialProfit;
    private int lowStockCount;
    private int expiringCount;
    private int expiredCount;
    private List<InventoryBatch> expiringBatches;
    private List<Product> lowStockProducts;
    
    public InventoryReport() {
        this.reportDate = LocalDate.now();
    }
    
    public LocalDate getReportDate() { return reportDate; }
    public void setReportDate(LocalDate reportDate) { this.reportDate = reportDate; }
    
    public int getTotalProducts() { return totalProducts; }
    public void setTotalProducts(int totalProducts) { this.totalProducts = totalProducts; }
    
    public int getTotalSuppliers() { return totalSuppliers; }
    public void setTotalSuppliers(int totalSuppliers) { this.totalSuppliers = totalSuppliers; }
    
    public int getTotalWarehouses() { return totalWarehouses; }
    public void setTotalWarehouses(int totalWarehouses) { this.totalWarehouses = totalWarehouses; }
    
    public BigDecimal getTotalInventoryValue() { return totalInventoryValue; }
    public void setTotalInventoryValue(BigDecimal totalInventoryValue) { this.totalInventoryValue = totalInventoryValue; }
    
    public BigDecimal getTotalRetailValue() { return totalRetailValue; }
    public void setTotalRetailValue(BigDecimal totalRetailValue) { this.totalRetailValue = totalRetailValue; }
    
    public BigDecimal getPotentialProfit() { return potentialProfit; }
    public void setPotentialProfit(BigDecimal potentialProfit) { this.potentialProfit = potentialProfit; }
    
    public int getLowStockCount() { return lowStockCount; }
    public void setLowStockCount(int lowStockCount) { this.lowStockCount = lowStockCount; }
    
    public int getExpiringCount() { return expiringCount; }
    public void setExpiringCount(int expiringCount) { this.expiringCount = expiringCount; }
    
    public int getExpiredCount() { return expiredCount; }
    public void setExpiredCount(int expiredCount) { this.expiredCount = expiredCount; }
    
    public List<InventoryBatch> getExpiringBatches() { return expiringBatches; }
    public void setExpiringBatches(List<InventoryBatch> expiringBatches) { this.expiringBatches = expiringBatches; }
    
    public List<Product> getLowStockProducts() { return lowStockProducts; }
    public void setLowStockProducts(List<Product> lowStockProducts) { this.lowStockProducts = lowStockProducts; }
}
