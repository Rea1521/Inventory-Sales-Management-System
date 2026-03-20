package com.inventory.dao;

import com.inventory.model.Sale;
import com.inventory.model.SaleItem;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SaleDAO {
    
    public List<Sale> getAllSales() {
        List<Sale> sales = new ArrayList<>();
        String sql = "SELECT * FROM sales ORDER BY sale_date DESC";
        
        System.out.println("?? [DEBUG] SaleDAO.getAllSales() called");
        
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) {
                System.err.println("? [ERROR] Database connection is NULL!");
                return sales;
            }
            System.out.println("? [DEBUG] Database connection obtained successfully");
            
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                
                System.out.println("? [DEBUG] Query executed successfully");
                
                while (rs.next()) {
                    Sale sale = mapResultSetToSale(rs);
                    sales.add(sale);
                    System.out.println("? Loaded sale: " + sale.getInvoiceNumber() + " - R" + sale.getTotalAmount());
                }
                System.out.println("? Total sales loaded: " + sales.size());
            }
        } catch (SQLException e) {
            System.err.println("? [ERROR] SQL Exception in getAllSales: " + e.getMessage());
            e.printStackTrace();
        }
        
        return sales;
    }
    
    public Sale getSaleById(int id) {
        String sql = "SELECT * FROM sales WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                Sale sale = mapResultSetToSale(rs);
                return sale;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return null;
    }
    
    public List<Sale> getRecentSales(int limit) {
        List<Sale> sales = new ArrayList<>();
        String sql = "SELECT * FROM sales ORDER BY sale_date DESC LIMIT ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, limit);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    sales.add(mapResultSetToSale(rs));
                }
                System.out.println("? Recent sales loaded: " + sales.size());
            }
        } catch (SQLException e) {
            System.err.println("? Error loading recent sales: " + e.getMessage());
            e.printStackTrace();
        }
        
        return sales;
    }
    
    public BigDecimal getTotalRevenueForPeriod(LocalDate startDate, LocalDate endDate) {
        String sql = "SELECT COALESCE(SUM(total_amount), 0) as total FROM sales " +
                     "WHERE DATE(sale_date) BETWEEN ? AND ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setDate(1, Date.valueOf(startDate));
            pstmt.setDate(2, Date.valueOf(endDate));
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                BigDecimal total = rs.getBigDecimal("total");
                System.out.println("? Total revenue for period: R" + total);
                return total;
            }
        } catch (SQLException e) {
            System.err.println("? Error calculating revenue: " + e.getMessage());
            e.printStackTrace();
        }
        
        return BigDecimal.ZERO;
    }
    
    public int getSalesCountForPeriod(LocalDate startDate, LocalDate endDate) {
        String sql = "SELECT COUNT(*) as count FROM sales " +
                     "WHERE DATE(sale_date) BETWEEN ? AND ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setDate(1, Date.valueOf(startDate));
            pstmt.setDate(2, Date.valueOf(endDate));
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("count");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return 0;
    }
    
    public boolean addSale(Sale sale) {
        Connection conn = null;
        PreparedStatement pstmt = null;
        PreparedStatement itemPstmt = null;
        
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);
            
            String sql = "INSERT INTO sales (customer_name, customer_email, total_amount, payment_method, invoice_number) " +
                        "VALUES (?, ?, ?, ?, ?) RETURNING id";
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, sale.getCustomerName());
            pstmt.setString(2, sale.getCustomerEmail());
            pstmt.setBigDecimal(3, sale.getTotalAmount());
            pstmt.setString(4, sale.getPaymentMethod());
            pstmt.setString(5, sale.getInvoiceNumber());
            
            ResultSet rs = pstmt.executeQuery();
            int saleId = 0;
            if (rs.next()) {
                saleId = rs.getInt(1);
                System.out.println("? Sale inserted with ID: " + saleId);
            }
            
            if (saleId == 0) {
                conn.rollback();
                return false;
            }
            
            String itemSql = "INSERT INTO sale_items (sale_id, product_id, quantity, unit_price, total_price, batch_id) " +
                            "VALUES (?, ?, ?, ?, ?, ?)";
            itemPstmt = conn.prepareStatement(itemSql);
            
            for (SaleItem item : sale.getItems()) {
                itemPstmt.setInt(1, saleId);
                itemPstmt.setInt(2, item.getProductId());
                itemPstmt.setInt(3, item.getQuantity());
                itemPstmt.setBigDecimal(4, item.getUnitPrice());
                itemPstmt.setBigDecimal(5, item.getTotalPrice());
                itemPstmt.setObject(6, item.getBatchId());
                itemPstmt.addBatch();
            }
            
            itemPstmt.executeBatch();

            updateProductQuantities(conn, sale.getItems());
            
            conn.commit();
            System.out.println(" Sale transaction committed successfully");
            return true;
            
        } catch (SQLException e) {
            System.err.println(" Error adding sale: " + e.getMessage());
            if (conn != null) {
                try {
                    conn.rollback();
                    System.out.println("?? Transaction rolled back");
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
    
    private Sale mapResultSetToSale(ResultSet rs) throws SQLException {
        Sale sale = new Sale();
        sale.setId(rs.getInt("id"));
        sale.setCustomerName(rs.getString("customer_name"));
        sale.setCustomerEmail(rs.getString("customer_email"));
        sale.setTotalAmount(rs.getBigDecimal("total_amount"));
        sale.setPaymentMethod(rs.getString("payment_method"));
        sale.setInvoiceNumber(rs.getString("invoice_number"));
        
        Timestamp timestamp = rs.getTimestamp("sale_date");
        if (timestamp != null) {
            sale.setSaleDate(timestamp.toLocalDateTime());
        }
        
        return sale;
    }

    private void updateProductQuantities(Connection conn, List<SaleItem> items) throws SQLException {
        String sql = "UPDATE products SET quantity = quantity - ? WHERE id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (SaleItem item : items) {
                pstmt.setInt(1, item.getQuantity());
                pstmt.setInt(2, item.getProductId());
                pstmt.addBatch();
                System.out.println("Updating product " + item.getProductId() + " - removing " + item.getQuantity() + " units");
            }
            int[] results = pstmt.executeBatch();
            System.out.println("Stock updated for " + results.length + " products");
        }
    }
}
