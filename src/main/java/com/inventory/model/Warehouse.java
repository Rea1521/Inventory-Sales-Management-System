package com.inventory.model;

public class Warehouse {
    private int id;
    private String name;
    private String location;
    private String manager;
    
    public Warehouse() {}
    
    public Warehouse(String name, String location) {
        this.name = name;
        this.location = location;
    }
    
    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    
    public String getManager() { return manager; }
    public void setManager(String manager) { this.manager = manager; }
}