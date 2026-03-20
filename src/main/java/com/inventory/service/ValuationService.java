package com.inventory.service;

import com.inventory.dao.DatabaseConnection;
import com.inventory.model.InventoryBatch;
import com.inventory.model.Product;
import com.inventory.model.SaleItem;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.sql.Date;
import java.time.LocalDate;
import java.util.*;

public class ValuationService {
    
    private Map<Integer, Queue<InventoryBatch>> productBatches;
    private Map<Integer, Product> productCache;
    
    public enum ValuationMethod {
        FIFO,
        LIFO,
        AVERAGE
    }
    
    public ValuationService() {
        this.productBatches = new HashMap<>();
        this.productCache = new HashMap<>();
        loadBatchesFromDatabase();
    }
    
    /**
     * Load all inventory batches from PostgreSQL database
     */
    private void loadBatchesFromDatabase() {
        String sql = "SELECT ib.*, p.name as product_name, p.cost as product_cost " +
                     "FROM inventory_batches ib " +
                     "JOIN products p ON ib.product_id = p.id " +
                     "WHERE ib.quantity > 0 " +
                     "AND (ib.expiry_date IS NULL OR ib.expiry_date > CURRENT_DATE) " +
                     "ORDER BY ib.received_date ASC, ib.id ASC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                InventoryBatch batch = mapResultSetToBatch(rs);
                addBatch(batch);
                
                // Cache product info
                Product product = new Product();
                product.setId(rs.getInt("product_id"));
                product.setName(rs.getString("product_name"));
                product.setCost(rs.getBigDecimal("product_cost"));
                productCache.put(product.getId(), product);
            }
            
            System.out.println(" Loaded " + productBatches.values().stream().mapToInt(Queue::size).sum() + 
                             " inventory batches from database");
            
        } catch (SQLException e) {
            System.err.println(" Error loading inventory batches: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Map ResultSet to InventoryBatch object
     */
    private InventoryBatch mapResultSetToBatch(ResultSet rs) throws SQLException {
        InventoryBatch batch = new InventoryBatch();
        batch.setId(rs.getInt("id"));
        batch.setProductId(rs.getInt("product_id"));
        batch.setWarehouseId(rs.getInt("warehouse_id"));
        batch.setBatchNumber(rs.getString("batch_number"));
        batch.setQuantity(rs.getInt("quantity"));
        batch.setPurchasePrice(rs.getBigDecimal("purchase_price"));
        
        Date manufactureDate = rs.getDate("manufacture_date");
        if (manufactureDate != null) {
            batch.setManufactureDate(manufactureDate.toLocalDate());
        }
        
        Date expiryDate = rs.getDate("expiry_date");
        if (expiryDate != null) {
            batch.setExpiryDate(expiryDate.toLocalDate());
        }
        
        Date receivedDate = rs.getDate("received_date");
        if (receivedDate != null) {
            batch.setReceivedDate(receivedDate.toLocalDate());
        }
        
        return batch;
    }
    
    /**
     * Calculate Cost of Goods Sold (COGS) using specified valuation method
     */
    public BigDecimal calculateCOGS(int productId, int quantitySold, ValuationMethod method) {
        if (quantitySold <= 0) {
            return BigDecimal.ZERO;
        }
        
        // Refresh batches for this product if needed
        if (!productBatches.containsKey(productId) || productBatches.get(productId).isEmpty()) {
            loadBatchesForProduct(productId);
        }
        
        switch (method) {
            case FIFO:
                return calculateFIFO(productId, quantitySold);
            case LIFO:
                return calculateLIFO(productId, quantitySold);
            case AVERAGE:
                return calculateAverage(productId, quantitySold);
            default:
                return BigDecimal.ZERO;
        }
    }
    
    /**
     * Load batches for a specific product from database
     */
    private void loadBatchesForProduct(int productId) {
        String sql = "SELECT ib.*, p.name as product_name, p.cost as product_cost " +
                     "FROM inventory_batches ib " +
                     "JOIN products p ON ib.product_id = p.id " +
                     "WHERE ib.product_id = ? AND ib.quantity > 0 " +
                     "AND (ib.expiry_date IS NULL OR ib.expiry_date > CURRENT_DATE) " +
                     "ORDER BY ib.received_date ASC, ib.id ASC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, productId);
            ResultSet rs = pstmt.executeQuery();
            
            Queue<InventoryBatch> batches = new LinkedList<>();
            while (rs.next()) {
                InventoryBatch batch = mapResultSetToBatch(rs);
                batches.add(batch);
            }
            
            productBatches.put(productId, batches);
            
        } catch (SQLException e) {
            System.err.println(" Error loading batches for product " + productId + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Calculate COGS using FIFO (First In, First Out) method
     */
    private BigDecimal calculateFIFO(int productId, int quantitySold) {
        BigDecimal totalCost = BigDecimal.ZERO;
        int remainingQuantity = quantitySold;
        
        Queue<InventoryBatch> batches = productBatches.get(productId);
        if (batches == null || batches.isEmpty()) {
            System.err.println(" No inventory batches found for product ID: " + productId);
            return totalCost;
        }
        
        List<InventoryBatch> tempList = new ArrayList<>();
        List<InventoryBatch> consumedBatches = new ArrayList<>();
        
        while (!batches.isEmpty() && remainingQuantity > 0) {
            InventoryBatch batch = batches.poll();
            int batchQuantity = batch.getQuantity();
            
            if (batchQuantity <= remainingQuantity) {
                // Consume entire batch
                BigDecimal batchCost = batch.getPurchasePrice()
                    .multiply(BigDecimal.valueOf(batchQuantity));
                totalCost = totalCost.add(batchCost);
                remainingQuantity -= batchQuantity;
                
                // Mark batch for database update (quantity will become 0)
                consumedBatches.add(batch);
            } else {
                // Partially consume batch
                BigDecimal batchCost = batch.getPurchasePrice()
                    .multiply(BigDecimal.valueOf(remainingQuantity));
                totalCost = totalCost.add(batchCost);
                
                // Update batch quantity
                batch.setQuantity(batchQuantity - remainingQuantity);
                tempList.add(batch);
                
                // Update remaining quantity in database
                updateBatchQuantity(batch.getId(), batch.getQuantity());
                
                remainingQuantity = 0;
            }
        }
        
        // Update database for fully consumed batches
        for (InventoryBatch batch : consumedBatches) {
            updateBatchQuantity(batch.getId(), 0);
        }
        
        // Restore remaining batches to queue
        batches.addAll(tempList);
        
        if (remainingQuantity > 0) {
            System.err.println(" Insufficient inventory for product " + productId + 
                             ". Short by " + remainingQuantity + " units");
        }
        
        return totalCost.setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Calculate COGS using LIFO (Last In, First Out) method
     */
    private BigDecimal calculateLIFO(int productId, int quantitySold) {
        BigDecimal totalCost = BigDecimal.ZERO;
        int remainingQuantity = quantitySold;
        
        Queue<InventoryBatch> batches = productBatches.get(productId);
        if (batches == null || batches.isEmpty()) {
            System.err.println(" No inventory batches found for product ID: " + productId);
            return totalCost;
        }
        
        // Convert to list sorted by received date DESC for LIFO
        List<InventoryBatch> batchList = new ArrayList<>(batches);
        batchList.sort((b1, b2) -> b2.getReceivedDate().compareTo(b1.getReceivedDate()));
        
        List<InventoryBatch> remainingBatches = new ArrayList<>();
        List<InventoryBatch> consumedBatches = new ArrayList<>();
        
        for (InventoryBatch batch : batchList) {
            if (remainingQuantity <= 0) {
                remainingBatches.add(batch);
                continue;
            }
            
            int batchQuantity = batch.getQuantity();
            
            if (batchQuantity <= remainingQuantity) {
                // Consume entire batch
                BigDecimal batchCost = batch.getPurchasePrice()
                    .multiply(BigDecimal.valueOf(batchQuantity));
                totalCost = totalCost.add(batchCost);
                remainingQuantity -= batchQuantity;
                consumedBatches.add(batch);
            } else {
                // Partially consume batch
                BigDecimal batchCost = batch.getPurchasePrice()
                    .multiply(BigDecimal.valueOf(remainingQuantity));
                totalCost = totalCost.add(batchCost);
                
                batch.setQuantity(batchQuantity - remainingQuantity);
                remainingBatches.add(batch);
                
                // Update remaining quantity in database
                updateBatchQuantity(batch.getId(), batch.getQuantity());
                
                remainingQuantity = 0;
            }
        }
        
        // Update database for fully consumed batches
        for (InventoryBatch batch : consumedBatches) {
            updateBatchQuantity(batch.getId(), 0);
        }
        
        // Rebuild queue with remaining batches
        productBatches.put(productId, new LinkedList<>(remainingBatches));
        
        if (remainingQuantity > 0) {
            System.err.println(" Insufficient inventory for product " + productId + 
                             ". Short by " + remainingQuantity + " units");
        }
        
        return totalCost.setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Calculate COGS using Average Cost method
     */
    private BigDecimal calculateAverage(int productId, int quantitySold) {
        Queue<InventoryBatch> batches = productBatches.get(productId);
        if (batches == null || batches.isEmpty()) {
            System.err.println(" No inventory batches found for product ID: " + productId);
            return BigDecimal.ZERO;
        }
        
        BigDecimal totalValue = BigDecimal.ZERO;
        int totalQuantity = 0;
        
        for (InventoryBatch batch : batches) {
            totalValue = totalValue.add(batch.getPurchasePrice()
                .multiply(BigDecimal.valueOf(batch.getQuantity())));
            totalQuantity += batch.getQuantity();
        }
        
        if (totalQuantity == 0) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal averageCost = totalValue.divide(BigDecimal.valueOf(totalQuantity), 
            4, RoundingMode.HALF_UP);
        
        // For average cost method, we need to consume proportionally from all batches
        return consumeFromBatchesAverage(productId, quantitySold, averageCost);
    }
    
    /**
     * Consume quantity using average cost method and update database
     */
    private BigDecimal consumeFromBatchesAverage(int productId, int quantitySold, BigDecimal averageCost) {
        BigDecimal totalCost = averageCost.multiply(BigDecimal.valueOf(quantitySold));
        int remainingQuantity = quantitySold;
        
        Queue<InventoryBatch> batches = productBatches.get(productId);
        List<InventoryBatch> tempList = new ArrayList<>();
        List<InventoryBatch> consumedBatches = new ArrayList<>();
        
        while (!batches.isEmpty() && remainingQuantity > 0) {
            InventoryBatch batch = batches.poll();
            int batchQuantity = batch.getQuantity();
            
            if (batchQuantity <= remainingQuantity) {
                // Consume entire batch
                remainingQuantity -= batchQuantity;
                consumedBatches.add(batch);
            } else {
                // Partially consume batch
                batch.setQuantity(batchQuantity - remainingQuantity);
                tempList.add(batch);
                
                // Update remaining quantity in database
                updateBatchQuantity(batch.getId(), batch.getQuantity());
                
                remainingQuantity = 0;
            }
        }
        
        // Update database for fully consumed batches
        for (InventoryBatch batch : consumedBatches) {
            updateBatchQuantity(batch.getId(), 0);
        }
        
        // Restore remaining batches
        batches.addAll(tempList);
        
        return totalCost.setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Update batch quantity in database
     */
    private void updateBatchQuantity(int batchId, int newQuantity) {
        String sql = "UPDATE inventory_batches SET quantity = ? WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, newQuantity);
            pstmt.setInt(2, batchId);
            pstmt.executeUpdate();
            
        } catch (SQLException e) {
            System.err.println(" Error updating batch quantity: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Add a new batch to inventory
     */
    public void addBatch(InventoryBatch batch) {
        productBatches.computeIfAbsent(batch.getProductId(), 
            k -> new LinkedList<>()).add(batch);
    }
    
    /**
     * Process a sale and update inventory using specified valuation method
     */
    public void processSale(List<SaleItem> items, ValuationMethod method) {
        System.out.println("Processing sale with " + items.size() + " items using " + method + " method");
        
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);
            
            for (SaleItem item : items) {
                BigDecimal cogs = calculateCOGS(item.getProductId(), item.getQuantity(), method);
                
                // Record COGS in sale_item
                String sql = "UPDATE sale_items SET cost_price = ? WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setBigDecimal(1, cogs);
                    pstmt.setInt(2, item.getId());
                    pstmt.executeUpdate();
                }
                
                System.out.println("  Product " + item.getProductId() + 
                                 ": Sold " + item.getQuantity() + " units, COGS: $" + cogs);
            }
            
            conn.commit();
            System.out.println(" Sale processed successfully with " + method + " valuation");
            
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            System.err.println(" Error processing sale: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Get current inventory value using specified valuation method
     */
    public BigDecimal getInventoryValue(ValuationMethod method) {
        BigDecimal totalValue = BigDecimal.ZERO;
        
        for (Map.Entry<Integer, Queue<InventoryBatch>> entry : productBatches.entrySet()) {
            int productId = entry.getKey();
            Queue<InventoryBatch> batches = entry.getValue();
            
            for (InventoryBatch batch : batches) {
                switch (method) {
                    case FIFO:
                    case LIFO:
                        totalValue = totalValue.add(batch.getPurchasePrice()
                            .multiply(BigDecimal.valueOf(batch.getQuantity())));
                        break;
                    case AVERAGE:
                        // For average, we need current average cost
                        BigDecimal avgCost = getAverageCost(productId);
                        totalValue = totalValue.add(avgCost
                            .multiply(BigDecimal.valueOf(batch.getQuantity())));
                        break;
                }
            }
        }
        
        return totalValue.setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * Get average cost for a product
     */
    public BigDecimal getAverageCost(int productId) {
        Queue<InventoryBatch> batches = productBatches.get(productId);
        if (batches == null || batches.isEmpty()) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal totalValue = BigDecimal.ZERO;
        int totalQuantity = 0;
        
        for (InventoryBatch batch : batches) {
            totalValue = totalValue.add(batch.getPurchasePrice()
                .multiply(BigDecimal.valueOf(batch.getQuantity())));
            totalQuantity += batch.getQuantity();
        }
        
        if (totalQuantity == 0) {
            return BigDecimal.ZERO;
        }
        
        return totalValue.divide(BigDecimal.valueOf(totalQuantity), 
            4, RoundingMode.HALF_UP);
    }
    
    /**
     * Get low stock alerts
     */
    public List<Map<String, Object>> getLowStockAlerts(int threshold) {
        List<Map<String, Object>> alerts = new ArrayList<>();
        String sql = "SELECT p.id, p.name, p.sku, SUM(ib.quantity) as total_quantity, " +
                     "p.reorder_level " +
                     "FROM products p " +
                     "LEFT JOIN inventory_batches ib ON p.id = ib.product_id " +
                     "GROUP BY p.id, p.name, p.sku, p.reorder_level " +
                     "HAVING COALESCE(SUM(ib.quantity), 0) <= p.reorder_level";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                Map<String, Object> alert = new HashMap<>();
                alert.put("productId", rs.getInt("id"));
                alert.put("productName", rs.getString("name"));
                alert.put("sku", rs.getString("sku"));
                alert.put("currentStock", rs.getInt("total_quantity"));
                alert.put("reorderLevel", rs.getInt("reorder_level"));
                alerts.add(alert);
            }
            
        } catch (SQLException e) {
            System.err.println(" Error getting low stock alerts: " + e.getMessage());
            e.printStackTrace();
        }
        
        return alerts;
    }
    
    /**
     * Get expiring batches
     */
    public List<InventoryBatch> getExpiringBatches(int daysThreshold) {
        List<InventoryBatch> expiringBatches = new ArrayList<>();
        LocalDate threshold = LocalDate.now().plusDays(daysThreshold);
        
        String sql = "SELECT ib.* FROM inventory_batches ib " +
                     "WHERE ib.expiry_date IS NOT NULL " +
                     "AND ib.expiry_date <= ? " +
                     "AND ib.expiry_date > CURRENT_DATE " +
                     "AND ib.quantity > 0 " +
                     "ORDER BY ib.expiry_date ASC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setDate(1, Date.valueOf(threshold));
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                expiringBatches.add(mapResultSetToBatch(rs));
            }
            
        } catch (SQLException e) {
            System.err.println(" Error getting expiring batches: " + e.getMessage());
            e.printStackTrace();
        }
        
        return expiringBatches;
    }
    
    /**
     * Refresh inventory data from database
     */
    public void refreshInventory() {
        productBatches.clear();
        loadBatchesFromDatabase();
        System.out.println(" Inventory data refreshed");
    }
    
    /**
     * Get inventory valuation report
     */
    public Map<String, Object> getValuationReport(ValuationMethod method) {
        Map<String, Object> report = new HashMap<>();
        report.put("valuationMethod", method.toString());
        report.put("totalValue", getInventoryValue(method));
        report.put("totalBatches", productBatches.values().stream().mapToInt(Queue::size).sum());
        report.put("productsWithStock", productBatches.size());
        
        List<Map<String, Object>> productDetails = new ArrayList<>();
        for (Map.Entry<Integer, Queue<InventoryBatch>> entry : productBatches.entrySet()) {
            int productId = entry.getKey();
            Queue<InventoryBatch> batches = entry.getValue();
            
            Map<String, Object> productInfo = new HashMap<>();
            productInfo.put("productId", productId);
            productInfo.put("productName", productCache.get(productId) != null ? 
                          productCache.get(productId).getName() : "Unknown");
            productInfo.put("batchCount", batches.size());
            productInfo.put("totalQuantity", batches.stream().mapToInt(InventoryBatch::getQuantity).sum());
            productInfo.put("averageCost", getAverageCost(productId));
            
            productDetails.add(productInfo);
        }
        
        report.put("productDetails", productDetails);
        return report;
    }
}