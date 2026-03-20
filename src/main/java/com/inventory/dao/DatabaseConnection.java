package com.inventory.dao;

import java.sql.*;

public class DatabaseConnection {
    // PostgreSQL connection parameters 
    private static final String URL = "jdbc:postgresql://localhost:5433/inventory_db";
    private static final String USERNAME = "postgres";
    private static final String PASSWORD = "Malema01!";

    public static Connection getConnection() {
        try {
            Class.forName("org.postgresql.Driver");
            Connection connection = DriverManager.getConnection(URL, USERNAME, PASSWORD);
            System.out.println("? PostgreSQL Database connected successfully on port 5433!");
            return connection;
        } catch (ClassNotFoundException e) {
            System.err.println("? PostgreSQL JDBC Driver not found!");
            e.printStackTrace();
        } catch (SQLException e) {
            System.err.println("? Database connection failed: " + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    public static void closeConnection(Connection connection) {
        if (connection != null) {
            try {
                connection.close();
                System.out.println("Database connection closed");
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}
