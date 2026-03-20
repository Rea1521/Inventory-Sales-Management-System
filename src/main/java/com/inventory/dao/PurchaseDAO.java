package com.inventory.dao;

import com.inventory.model.Purchase;
import com.inventory.model.PurchaseItem;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PurchaseDAO {
    
    public List<Purchase> getAllPurchases() {
        List<Purchase> purchases = new ArrayList<>();
        String sql = "SELECT * FROM purchases ORDER BY purchase_date DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                Purchase purchase = mapResultSetToPurchase(rs);
                purchase.setItems(getPurchaseItems(purchase.getId()));
                purchases.add(purchase);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return purchases;
    }
    
    public Purchase getPurchaseById(int id) {
        String sql = "SELECT * FROM purchases WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                Purchase purchase = mapResultSetToPurchase(rs);
                purchase.setItems(getPurchaseItems(purchase.getId()));
                return purchase;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return null;
    }
    
    public List<Purchase> getPurchasesBySupplier(int supplierId) {
        List<Purchase> purchases = new ArrayList<>();
        String sql = "SELECT * FROM purchases WHERE supplier_id = ? ORDER BY purchase_date DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, supplierId);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                Purchase purchase = mapResultSetToPurchase(rs);
                purchase.setItems(getPurchaseItems(purchase.getId()));
                purchases.add(purchase);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return purchases;
    }
    
    public boolean addPurchase(Purchase purchase) {
        Connection conn = null;
        PreparedStatement pstmt = null;
        PreparedStatement itemPstmt = null;
        
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);
            
            // Insert purchase
            String sql = "INSERT INTO purchases (supplier_id, total_amount, status) " +
                        "VALUES (?, ?, ?)";
            pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            pstmt.setInt(1, purchase.getSupplierId());
            pstmt.setBigDecimal(2, purchase.getTotalAmount());
            pstmt.setString(3, purchase.getStatus());
            
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows == 0) {
                conn.rollback();
                return false;
            }
            
            ResultSet generatedKeys = pstmt.getGeneratedKeys();
            if (!generatedKeys.next()) {
                conn.rollback();
                return false;
            }
            
            int purchaseId = generatedKeys.getInt(1);
            
            // Insert purchase items
            String itemSql = "INSERT INTO purchase_items (purchase_id, product_id, quantity, unit_price, total_price) " +
                            "VALUES (?, ?, ?, ?, ?)";
            itemPstmt = conn.prepareStatement(itemSql);
            
            for (PurchaseItem item : purchase.getItems()) {
                itemPstmt.setInt(1, purchaseId);
                itemPstmt.setInt(2, item.getProductId());
                itemPstmt.setInt(3, item.getQuantity());
                itemPstmt.setBigDecimal(4, item.getUnitPrice());
                itemPstmt.setBigDecimal(5, item.getTotalPrice());
                itemPstmt.addBatch();
            }
            
            itemPstmt.executeBatch();
            
            // Update product quantities
            updateProductQuantities(conn, purchase.getItems());
            
            conn.commit();
            return true;
            
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            e.printStackTrace();
            return false;
        } finally {
            try {
                if (pstmt != null) pstmt.close();
                if (itemPstmt != null) itemPstmt.close();
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
    
    private void updateProductQuantities(Connection conn, List<PurchaseItem> items) throws SQLException {
        String sql = "UPDATE products SET quantity = quantity + ? WHERE id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (PurchaseItem item : items) {
                pstmt.setInt(1, item.getQuantity());
                pstmt.setInt(2, item.getProductId());
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        }
    }
    
    private List<PurchaseItem> getPurchaseItems(int purchaseId) {
        List<PurchaseItem> items = new ArrayList<>();
        String sql = "SELECT * FROM purchase_items WHERE purchase_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, purchaseId);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                PurchaseItem item = new PurchaseItem();
                item.setId(rs.getInt("id"));
                item.setPurchaseId(rs.getInt("purchase_id"));
                item.setProductId(rs.getInt("product_id"));
                item.setQuantity(rs.getInt("quantity"));
                item.setUnitPrice(rs.getBigDecimal("unit_price"));
                item.setTotalPrice(rs.getBigDecimal("total_price"));
                items.add(item);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return items;
    }
    
    private Purchase mapResultSetToPurchase(ResultSet rs) throws SQLException {
        Purchase purchase = new Purchase();
        purchase.setId(rs.getInt("id"));
        purchase.setSupplierId(rs.getInt("supplier_id"));
        purchase.setTotalAmount(rs.getBigDecimal("total_amount"));
        purchase.setStatus(rs.getString("status"));
        
        Timestamp timestamp = rs.getTimestamp("purchase_date");
        if (timestamp != null) {
            purchase.setPurchaseDate(timestamp.toLocalDateTime());
        }
        
        return purchase;
    }
    
    public boolean updatePurchaseStatus(int purchaseId, String status) {
        String sql = "UPDATE purchases SET status = ? WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, status);
            pstmt.setInt(2, purchaseId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return false;
    }
    
    public BigDecimal getTotalPurchasesForPeriod(Date startDate, Date endDate) {
        String sql = "SELECT COALESCE(SUM(total_amount), 0) as total FROM purchases " +
                     "WHERE purchase_date BETWEEN ? AND ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setDate(1, startDate);
            pstmt.setDate(2, endDate);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getBigDecimal("total");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return BigDecimal.ZERO;
    }
}