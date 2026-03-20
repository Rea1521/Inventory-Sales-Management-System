package com.inventory.dao;

import com.inventory.model.Supplier;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SupplierDAO {
    
    public List<Supplier> getAllSuppliers() {
        List<Supplier> suppliers = new ArrayList<>();
        String sql = "SELECT * FROM suppliers ORDER BY name";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                suppliers.add(mapResultSetToSupplier(rs));
            }
            System.out.println("? Loaded " + suppliers.size() + " suppliers");
        } catch (SQLException e) {
            System.err.println("? Error loading suppliers: " + e.getMessage());
            e.printStackTrace();
        }
        
        return suppliers;
    }
    
    public Supplier getSupplierById(int id) {
        String sql = "SELECT * FROM suppliers WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToSupplier(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return null;
    }
    
    public List<Supplier> searchSuppliers(String searchTerm) {
        List<Supplier> suppliers = new ArrayList<>();
        String sql = "SELECT * FROM suppliers WHERE " +
                     "LOWER(name) LIKE LOWER(?) OR " +
                     "LOWER(contact_person) LIKE LOWER(?) OR " +
                     "LOWER(email) LIKE LOWER(?) OR " +
                     "LOWER(phone) LIKE LOWER(?) " +
                     "ORDER BY name";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            String searchPattern = "%" + searchTerm + "%";
            for (int i = 1; i <= 4; i++) {
                pstmt.setString(i, searchPattern);
            }
            
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                suppliers.add(mapResultSetToSupplier(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return suppliers;
    }
    
    public boolean addSupplier(Supplier supplier) {
        String sql = "INSERT INTO suppliers (name, contact_person, email, phone, alternative_phone, " +
                     "fax, address, city, province, postal_code, country, vat_number, payment_terms) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            pstmt.setString(1, supplier.getName());
            pstmt.setString(2, supplier.getContactPerson());
            pstmt.setString(3, supplier.getEmail());
            pstmt.setString(4, supplier.getPhone());
            pstmt.setString(5, supplier.getAlternativePhone());
            pstmt.setString(6, supplier.getFax());
            pstmt.setString(7, supplier.getAddress());
            pstmt.setString(8, supplier.getCity());
            pstmt.setString(9, supplier.getProvince());
            pstmt.setString(10, supplier.getPostalCode());
            pstmt.setString(11, supplier.getCountry() != null ? supplier.getCountry() : "South Africa");
            pstmt.setString(12, supplier.getVatNumber());
            pstmt.setString(13, supplier.getPaymentTerms());
            
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                ResultSet generatedKeys = pstmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    supplier.setId(generatedKeys.getInt(1));
                }
                System.out.println("? Supplier added: " + supplier.getName());
                return true;
            }
        } catch (SQLException e) {
            System.err.println("? Error adding supplier: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }
    
    public boolean updateSupplier(Supplier supplier) {
        String sql = "UPDATE suppliers SET name = ?, contact_person = ?, email = ?, " +
                     "phone = ?, alternative_phone = ?, fax = ?, address = ?, city = ?, " +
                     "province = ?, postal_code = ?, country = ?, vat_number = ?, payment_terms = ? " +
                     "WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, supplier.getName());
            pstmt.setString(2, supplier.getContactPerson());
            pstmt.setString(3, supplier.getEmail());
            pstmt.setString(4, supplier.getPhone());
            pstmt.setString(5, supplier.getAlternativePhone());
            pstmt.setString(6, supplier.getFax());
            pstmt.setString(7, supplier.getAddress());
            pstmt.setString(8, supplier.getCity());
            pstmt.setString(9, supplier.getProvince());
            pstmt.setString(10, supplier.getPostalCode());
            pstmt.setString(11, supplier.getCountry());
            pstmt.setString(12, supplier.getVatNumber());
            pstmt.setString(13, supplier.getPaymentTerms());
            pstmt.setInt(14, supplier.getId());
            
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("? Error updating supplier: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }
    
    public boolean deleteSupplier(int id) {
        String sql = "DELETE FROM suppliers WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("? Error deleting supplier: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }
    
    private Supplier mapResultSetToSupplier(ResultSet rs) throws SQLException {
        Supplier supplier = new Supplier();
        supplier.setId(rs.getInt("id"));
        supplier.setName(rs.getString("name"));
        supplier.setContactPerson(rs.getString("contact_person"));
        supplier.setEmail(rs.getString("email"));
        supplier.setPhone(rs.getString("phone"));
        supplier.setAlternativePhone(rs.getString("alternative_phone"));
        supplier.setFax(rs.getString("fax"));
        supplier.setAddress(rs.getString("address"));
        supplier.setCity(rs.getString("city"));
        supplier.setProvince(rs.getString("province"));
        supplier.setPostalCode(rs.getString("postal_code"));
        supplier.setCountry(rs.getString("country"));
        supplier.setVatNumber(rs.getString("vat_number"));
        supplier.setPaymentTerms(rs.getString("payment_terms"));
        
        Timestamp timestamp = rs.getTimestamp("created_at");
        if (timestamp != null) {
            supplier.setCreatedAt(timestamp.toLocalDateTime());
        }
        
        timestamp = rs.getTimestamp("updated_at");
        if (timestamp != null) {
            supplier.setUpdatedAt(timestamp.toLocalDateTime());
        }
        
        return supplier;
    }
}
