package com.inventory.dao;

import com.inventory.model.Customer;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO {
    
    public List<Customer> getAllCustomers() {
        List<Customer> customers = new ArrayList<>();
        String sql = "SELECT * FROM customers ORDER BY id DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                customers.add(mapResultSetToCustomer(rs));
            }
            System.out.println("? Loaded " + customers.size() + " customers");
        } catch (SQLException e) {
            System.err.println("? Error loading customers: " + e.getMessage());
            e.printStackTrace();
        }
        
        return customers;
    }
    
    public Customer getCustomerById(int id) {
        String sql = "SELECT * FROM customers WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToCustomer(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return null;
    }
    
    public List<Customer> searchCustomers(String searchTerm) {
        List<Customer> customers = new ArrayList<>();
        String sql = "SELECT * FROM customers WHERE " +
                     "LOWER(first_name) LIKE LOWER(?) OR " +
                     "LOWER(last_name) LIKE LOWER(?) OR " +
                     "LOWER(email) LIKE LOWER(?) OR " +
                     "LOWER(phone) LIKE LOWER(?) OR " +
                     "LOWER(company_name) LIKE LOWER(?) " +
                     "ORDER BY id DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            String searchPattern = "%" + searchTerm + "%";
            for (int i = 1; i <= 5; i++) {
                pstmt.setString(i, searchPattern);
            }
            
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                customers.add(mapResultSetToCustomer(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return customers;
    }
    
    public boolean addCustomer(Customer customer) {
        String sql = "INSERT INTO customers (first_name, last_name, company_name, id_number, " +
                     "vat_number, email, phone, alternative_phone, address, city, province, " +
                     "postal_code, country, loyalty_points, customer_type) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            pstmt.setString(1, customer.getFirstName());
            pstmt.setString(2, customer.getLastName());
            pstmt.setString(3, customer.getCompanyName());
            pstmt.setString(4, customer.getIdNumber());
            pstmt.setString(5, customer.getVatNumber());
            pstmt.setString(6, customer.getEmail());
            pstmt.setString(7, customer.getPhone());
            pstmt.setString(8, customer.getAlternativePhone());
            pstmt.setString(9, customer.getAddress());
            pstmt.setString(10, customer.getCity());
            pstmt.setString(11, customer.getProvince());
            pstmt.setString(12, customer.getPostalCode());
            pstmt.setString(13, customer.getCountry() != null ? customer.getCountry() : "South Africa");
            pstmt.setInt(14, customer.getLoyaltyPoints());
            pstmt.setString(15, customer.getCustomerType() != null ? customer.getCustomerType() : "Retail");
            
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                ResultSet generatedKeys = pstmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    customer.setId(generatedKeys.getInt(1));
                }
                System.out.println("? Customer added: " + customer.getFullName());
                return true;
            }
        } catch (SQLException e) {
            System.err.println("? Error adding customer: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }
    
    public boolean updateCustomer(Customer customer) {
        String sql = "UPDATE customers SET first_name = ?, last_name = ?, company_name = ?, " +
                     "id_number = ?, vat_number = ?, email = ?, phone = ?, alternative_phone = ?, " +
                     "address = ?, city = ?, province = ?, postal_code = ?, country = ?, " +
                     "loyalty_points = ?, customer_type = ? WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, customer.getFirstName());
            pstmt.setString(2, customer.getLastName());
            pstmt.setString(3, customer.getCompanyName());
            pstmt.setString(4, customer.getIdNumber());
            pstmt.setString(5, customer.getVatNumber());
            pstmt.setString(6, customer.getEmail());
            pstmt.setString(7, customer.getPhone());
            pstmt.setString(8, customer.getAlternativePhone());
            pstmt.setString(9, customer.getAddress());
            pstmt.setString(10, customer.getCity());
            pstmt.setString(11, customer.getProvince());
            pstmt.setString(12, customer.getPostalCode());
            pstmt.setString(13, customer.getCountry());
            pstmt.setInt(14, customer.getLoyaltyPoints());
            pstmt.setString(15, customer.getCustomerType());
            pstmt.setInt(16, customer.getId());
            
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("? Error updating customer: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }
    
    public boolean deleteCustomer(int id) {
        String sql = "DELETE FROM customers WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("? Error deleting customer: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }
    
    public boolean addLoyaltyPoints(int customerId, int points) {
        String sql = "UPDATE customers SET loyalty_points = loyalty_points + ? WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, points);
            pstmt.setInt(2, customerId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return false;
    }
    
    public List<Customer> getCustomersByType(String customerType) {
        List<Customer> customers = new ArrayList<>();
        String sql = "SELECT * FROM customers WHERE customer_type = ? ORDER BY id DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, customerType);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                customers.add(mapResultSetToCustomer(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return customers;
    }
    
    private Customer mapResultSetToCustomer(ResultSet rs) throws SQLException {
        Customer customer = new Customer();
        customer.setId(rs.getInt("id"));
        customer.setFirstName(rs.getString("first_name"));
        customer.setLastName(rs.getString("last_name"));
        customer.setCompanyName(rs.getString("company_name"));
        customer.setIdNumber(rs.getString("id_number"));
        customer.setVatNumber(rs.getString("vat_number"));
        customer.setEmail(rs.getString("email"));
        customer.setPhone(rs.getString("phone"));
        customer.setAlternativePhone(rs.getString("alternative_phone"));
        customer.setAddress(rs.getString("address"));
        customer.setCity(rs.getString("city"));
        customer.setProvince(rs.getString("province"));
        customer.setPostalCode(rs.getString("postal_code"));
        customer.setCountry(rs.getString("country"));
        customer.setLoyaltyPoints(rs.getInt("loyalty_points"));
        customer.setCustomerType(rs.getString("customer_type"));
        
        Timestamp timestamp = rs.getTimestamp("created_at");
        if (timestamp != null) {
            customer.setCreatedAt(timestamp.toLocalDateTime());
        }
        
        return customer;
    }
}
