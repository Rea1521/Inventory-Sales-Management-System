package com.inventory.service;

import com.inventory.dao.ProductDAO;
import com.inventory.dao.PurchaseDAO;
import com.inventory.dao.SaleDAO;
import com.inventory.model.InventoryBatch;
import com.inventory.model.Product;
import com.inventory.model.PurchaseItem;
import com.inventory.model.SaleItem;
import com.inventory.model.Warehouse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class InventoryService {
    
    private ProductDAO productDAO;
    private PurchaseDAO purchaseDAO;
    private SaleDAO saleDAO;
    private ValuationService valuationService;
    private Map<Integer, List<InventoryBatch>> warehouseInventory;
    private Map<Integer, Warehouse> warehouses;
    
    public InventoryService() {
        this.productDAO = new ProductDAO();
        this.purchaseDAO = new PurchaseDAO();
        this.saleDAO = new SaleDAO();
        this.valuationService = new ValuationService();
        this.warehouseInventory = new HashMap<>();
        this.warehouses = new HashMap<>();
        initializeWarehouses();
    }
    
    private void initializeWarehouses() {
        // Initialize default warehouses
        Warehouse mainWarehouse = new Warehouse("Main Warehouse", "123 Main St");
        Warehouse northWarehouse = new Warehouse("North Branch", "456 North Ave");
        
        warehouses.put(1, mainWarehouse);
        warehouses.put(2, northWarehouse);
        
        // Initialize inventory for each warehouse
        warehouseInventory.put(1, new ArrayList<>());
        warehouseInventory.put(2, new ArrayList<>());
    }
    
    public void addStock(int productId, int quantity, BigDecimal purchasePrice, 
                         int warehouseId, String batchNumber, LocalDate expiryDate) {
        Product product = productDAO.getProductById(productId);
        if (product == null) {
            throw new IllegalArgumentException("Product not found");
        }
        
        // Create new batch
        InventoryBatch batch = new InventoryBatch();
        batch.setProductId(productId);
        batch.setWarehouseId(warehouseId);
        batch.setBatchNumber(batchNumber);
        batch.setQuantity(quantity);
        batch.setPurchasePrice(purchasePrice);
        batch.setReceivedDate(LocalDate.now());
        batch.setExpiryDate(expiryDate);
        
        // Add to warehouse inventory
        List<InventoryBatch> warehouseBatches = warehouseInventory.get(warehouseId);
        if (warehouseBatches == null) {
            warehouseBatches = new ArrayList<>();
            warehouseInventory.put(warehouseId, warehouseBatches);
        }
        warehouseBatches.add(batch);
        
        // Update product total quantity
        product.setQuantity(product.getQuantity() + quantity);
        productDAO.updateProduct(product);
        
        // Add to valuation service
        valuationService.addBatch(batch);
    }
    
    public boolean removeStock(int productId, int quantity, int warehouseId, 
                                ValuationService.ValuationMethod method) {
        Product product = productDAO.getProductById(productId);
        if (product == null || product.getQuantity() < quantity) {
            return false;
        }
        
        List<InventoryBatch> batches = warehouseInventory.get(warehouseId);
        if (batches == null || batches.isEmpty()) {
            return false;
        }
        
        // Filter batches for this product
        List<InventoryBatch> productBatches = batches.stream()
            .filter(b -> b.getProductId() == productId && !b.isExpired())
            .collect(Collectors.toList());
        
        int remainingToRemove = quantity;
        BigDecimal totalCost = BigDecimal.ZERO;
        
        if (method == ValuationService.ValuationMethod.FIFO) {
            // FIFO: remove from oldest batches first
            productBatches.sort((b1, b2) -> b1.getReceivedDate().compareTo(b2.getReceivedDate()));
            
            for (InventoryBatch batch : productBatches) {
                if (remainingToRemove <= 0) break;
                
                int batchQuantity = batch.getQuantity();
                if (batchQuantity <= remainingToRemove) {
                    totalCost = totalCost.add(batch.getPurchasePrice()
                        .multiply(BigDecimal.valueOf(batchQuantity)));
                    remainingToRemove -= batchQuantity;
                    batch.setQuantity(0);
                    batches.remove(batch);
                } else {
                    totalCost = totalCost.add(batch.getPurchasePrice()
                        .multiply(BigDecimal.valueOf(remainingToRemove)));
                    batch.setQuantity(batchQuantity - remainingToRemove);
                    remainingToRemove = 0;
                }
            }
        } else if (method == ValuationService.ValuationMethod.LIFO) {
            // LIFO: remove from newest batches first
            productBatches.sort((b1, b2) -> b2.getReceivedDate().compareTo(b1.getReceivedDate()));
            
            for (InventoryBatch batch : productBatches) {
                if (remainingToRemove <= 0) break;
                
                int batchQuantity = batch.getQuantity();
                if (batchQuantity <= remainingToRemove) {
                    totalCost = totalCost.add(batch.getPurchasePrice()
                        .multiply(BigDecimal.valueOf(batchQuantity)));
                    remainingToRemove -= batchQuantity;
                    batch.setQuantity(0);
                    batches.remove(batch);
                } else {
                    totalCost = totalCost.add(batch.getPurchasePrice()
                        .multiply(BigDecimal.valueOf(remainingToRemove)));
                    batch.setQuantity(batchQuantity - remainingToRemove);
                    remainingToRemove = 0;
                }
            }
        }
        
        // Update product quantity
        product.setQuantity(product.getQuantity() - quantity);
        productDAO.updateProduct(product);
        
        return remainingToRemove == 0;
    }
    
    public List<InventoryBatch> getExpiringBatches(int daysThreshold) {
        List<InventoryBatch> expiringBatches = new ArrayList<>();
        LocalDate threshold = LocalDate.now().plusDays(daysThreshold);
        
        for (List<InventoryBatch> batches : warehouseInventory.values()) {
            for (InventoryBatch batch : batches) {
                if (batch.getExpiryDate() != null && 
                    !batch.isExpired() && 
                    batch.getExpiryDate().isBefore(threshold)) {
                    expiringBatches.add(batch);
                }
            }
        }
        
        return expiringBatches;
    }
    
    public List<InventoryBatch> getExpiredBatches() {
        List<InventoryBatch> expiredBatches = new ArrayList<>();
        
        for (List<InventoryBatch> batches : warehouseInventory.values()) {
            for (InventoryBatch batch : batches) {
                if (batch.isExpired()) {
                    expiredBatches.add(batch);
                }
            }
        }
        
        return expiredBatches;
    }
    
    public void transferStock(int productId, int quantity, int fromWarehouseId, int toWarehouseId) {
        if (fromWarehouseId == toWarehouseId) {
            throw new IllegalArgumentException("Source and destination warehouses are the same");
        }
        
        List<InventoryBatch> fromBatches = warehouseInventory.get(fromWarehouseId);
        List<InventoryBatch> toBatches = warehouseInventory.get(toWarehouseId);
        
        if (fromBatches == null || toBatches == null) {
            throw new IllegalArgumentException("Warehouse not found");
        }
        
        int remainingToTransfer = quantity;
        
        // Find batches to transfer (FIFO order)
        List<InventoryBatch> productBatches = fromBatches.stream()
            .filter(b -> b.getProductId() == productId && b.getQuantity() > 0)
            .sorted((b1, b2) -> b1.getReceivedDate().compareTo(b2.getReceivedDate()))
            .collect(Collectors.toList());
        
        for (InventoryBatch batch : productBatches) {
            if (remainingToTransfer <= 0) break;
            
            int batchQuantity = batch.getQuantity();
            if (batchQuantity <= remainingToTransfer) {
                // Transfer entire batch
                InventoryBatch newBatch = cloneBatch(batch);
                newBatch.setWarehouseId(toWarehouseId);
                newBatch.setQuantity(batchQuantity);
                toBatches.add(newBatch);
                
                batch.setQuantity(0);
                remainingToTransfer -= batchQuantity;
            } else {
                // Transfer partial batch
                InventoryBatch newBatch = cloneBatch(batch);
                newBatch.setWarehouseId(toWarehouseId);
                newBatch.setQuantity(remainingToTransfer);
                toBatches.add(newBatch);
                
                batch.setQuantity(batchQuantity - remainingToTransfer);
                remainingToTransfer = 0;
            }
        }
        
        // Clean up empty batches
        fromBatches.removeIf(b -> b.getQuantity() == 0);
    }
    
    private InventoryBatch cloneBatch(InventoryBatch original) {
        InventoryBatch clone = new InventoryBatch();
        clone.setProductId(original.getProductId());
        clone.setBatchNumber(original.getBatchNumber());
        clone.setPurchasePrice(original.getPurchasePrice());
        clone.setManufactureDate(original.getManufactureDate());
        clone.setExpiryDate(original.getExpiryDate());
        clone.setReceivedDate(original.getReceivedDate());
        return clone;
    }
    
    public Map<Integer, Integer> getWarehouseStock(int productId) {
        Map<Integer, Integer> stockByWarehouse = new HashMap<>();
        
        for (Map.Entry<Integer, List<InventoryBatch>> entry : warehouseInventory.entrySet()) {
            int warehouseId = entry.getKey();
            int totalQuantity = entry.getValue().stream()
                .filter(b -> b.getProductId() == productId)
                .mapToInt(InventoryBatch::getQuantity)
                .sum();
            
            if (totalQuantity > 0) {
                stockByWarehouse.put(warehouseId, totalQuantity);
            }
        }
        
        return stockByWarehouse;
    }
    
    public List<Warehouse> getAllWarehouses() {
        return new ArrayList<>(warehouses.values());
    }
    
    public Warehouse getWarehouse(int warehouseId) {
        return warehouses.get(warehouseId);
    }
    
    public void addWarehouse(Warehouse warehouse) {
        warehouses.put(warehouse.getId(), warehouse);
        warehouseInventory.put(warehouse.getId(), new ArrayList<>());
    }
    
    public BigDecimal calculateInventoryValue() {
        BigDecimal totalValue = BigDecimal.ZERO;
        
        for (List<InventoryBatch> batches : warehouseInventory.values()) {
            for (InventoryBatch batch : batches) {
                if (!batch.isExpired()) {
                    totalValue = totalValue.add(
                        batch.getPurchasePrice().multiply(BigDecimal.valueOf(batch.getQuantity()))
                    );
                }
            }
        }
        
        return totalValue;
    }
    
    public BigDecimal calculateRetailValue() {
        BigDecimal totalValue = BigDecimal.ZERO;
        
        for (List<InventoryBatch> batches : warehouseInventory.values()) {
            for (InventoryBatch batch : batches) {
                if (!batch.isExpired()) {
                    Product product = productDAO.getProductById(batch.getProductId());
                    if (product != null) {
                        totalValue = totalValue.add(
                            product.getPrice().multiply(BigDecimal.valueOf(batch.getQuantity()))
                        );
                    }
                }
            }
        }
        
        return totalValue;
    }
    
    public List<InventoryBatch> getLowStockBatches(int threshold) {
        List<InventoryBatch> lowStockBatches = new ArrayList<>();
        
        for (List<InventoryBatch> batches : warehouseInventory.values()) {
            for (InventoryBatch batch : batches) {
                if (batch.getQuantity() <= threshold && !batch.isExpired()) {
                    lowStockBatches.add(batch);
                }
            }
        }
        
        return lowStockBatches;
    }
    
    public Map<String, Object> getInventoryDashboard() {
        Map<String, Object> dashboard = new HashMap<>();
        
        int totalProducts = productDAO.getAllProducts().size();
        long lowStockItems = productDAO.getLowStockProducts().size();
        BigDecimal totalValue = calculateInventoryValue();
        BigDecimal retailValue = calculateRetailValue();
        int expiringItems = getExpiringBatches(30).size();
        int expiredItems = getExpiredBatches().size();
        
        dashboard.put("totalProducts", totalProducts);
        dashboard.put("lowStockItems", lowStockItems);
        dashboard.put("totalValue", totalValue);
        dashboard.put("retailValue", retailValue);
        dashboard.put("potentialProfit", retailValue.subtract(totalValue));
        dashboard.put("expiringItems", expiringItems);
        dashboard.put("expiredItems", expiredItems);
        
        return dashboard;
    }
}