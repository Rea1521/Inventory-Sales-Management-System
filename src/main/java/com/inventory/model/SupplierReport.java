package com.inventory.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class SupplierReport {
    private int supplierId;
    private String supplierName;
    private String contactPerson;
    private String email;
    private String phone;
    private int totalProducts;
    private int totalPurchases;
    private BigDecimal totalPurchaseValue;
    private LocalDate lastPurchaseDate;
    private BigDecimal averagePurchaseValue;
    private List<Purchase> recentPurchases;
    
    public SupplierReport() {}
    
    public int getSupplierId() { return supplierId; }
    public void setSupplierId(int supplierId) { this.supplierId = supplierId; }
    
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    
    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    
    public int getTotalProducts() { return totalProducts; }
    public void setTotalProducts(int totalProducts) { this.totalProducts = totalProducts; }
    
    public int getTotalPurchases() { return totalPurchases; }
    public void setTotalPurchases(int totalPurchases) { this.totalPurchases = totalPurchases; }
    
    public BigDecimal getTotalPurchaseValue() { return totalPurchaseValue; }
    public void setTotalPurchaseValue(BigDecimal totalPurchaseValue) { this.totalPurchaseValue = totalPurchaseValue; }
    
    public LocalDate getLastPurchaseDate() { return lastPurchaseDate; }
    public void setLastPurchaseDate(LocalDate lastPurchaseDate) { this.lastPurchaseDate = lastPurchaseDate; }
    
    public BigDecimal getAveragePurchaseValue() { return averagePurchaseValue; }
    public void setAveragePurchaseValue(BigDecimal averagePurchaseValue) { this.averagePurchaseValue = averagePurchaseValue; }
    
    public List<Purchase> getRecentPurchases() { return recentPurchases; }
    public void setRecentPurchases(List<Purchase> recentPurchases) { this.recentPurchases = recentPurchases; }
}
