-- Drop database if exists (for clean reinstall)
DROP DATABASE IF EXISTS inventory_db;

-- Create database
CREATE DATABASE inventory_db;

-- Connect to the database 
-- \c inventory_db;

-- Create sequences for auto-increment
CREATE SEQUENCE IF NOT EXISTS suppliers_id_seq;
CREATE SEQUENCE IF NOT EXISTS products_id_seq;
CREATE SEQUENCE IF NOT EXISTS warehouses_id_seq;
CREATE SEQUENCE IF NOT EXISTS inventory_batches_id_seq;
CREATE SEQUENCE IF NOT EXISTS purchases_id_seq;
CREATE SEQUENCE IF NOT EXISTS purchase_items_id_seq;
CREATE SEQUENCE IF NOT EXISTS sales_id_seq;
CREATE SEQUENCE IF NOT EXISTS sale_items_id_seq;
CREATE SEQUENCE IF NOT EXISTS customers_id_seq;

-- Suppliers table 
CREATE TABLE IF NOT EXISTS suppliers (
    id INTEGER PRIMARY KEY DEFAULT nextval('suppliers_id_seq'),
    name VARCHAR(100) NOT NULL,
    contact_person VARCHAR(100),
    email VARCHAR(100),
    phone VARCHAR(15), -- SA format: +27 XX XXX XXXX
    alternative_phone VARCHAR(15),
    fax VARCHAR(15),
    address TEXT,
    city VARCHAR(50),
    province VARCHAR(30), -- Gauteng, Western Cape, etc.
    postal_code VARCHAR(10),
    country VARCHAR(50) DEFAULT 'South Africa',
    vat_number VARCHAR(20), -- South African VAT number
    payment_terms VARCHAR(50), -- e.g., "30 days", "COD"
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Products table 
CREATE TABLE IF NOT EXISTS products (
    id INTEGER PRIMARY KEY DEFAULT nextval('products_id_seq'),
    name VARCHAR(200) NOT NULL,
    sku VARCHAR(50) UNIQUE,
    description TEXT,
    category VARCHAR(50),
    price DECIMAL(10,2), -- In Rand (R)
    cost DECIMAL(10,2), -- In Rand (R)
    quantity INTEGER DEFAULT 0,
    reorder_level INTEGER DEFAULT 5,
    supplier_id INTEGER REFERENCES suppliers(id),
    vat_rate DECIMAL(5,2) DEFAULT 15.00, -- SA VAT is 15%
    is_vat_inclusive BOOLEAN DEFAULT true,
    barcode VARCHAR(50),
    weight_kg DECIMAL(10,2),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Warehouses table 
CREATE TABLE IF NOT EXISTS warehouses (
    id INTEGER PRIMARY KEY DEFAULT nextval('warehouses_id_seq'),
    name VARCHAR(100) NOT NULL,
    code VARCHAR(20) UNIQUE,
    address TEXT,
    city VARCHAR(50),
    province VARCHAR(30),
    postal_code VARCHAR(10),
    country VARCHAR(50) DEFAULT 'South Africa',
    manager VARCHAR(100),
    manager_phone VARCHAR(15),
    manager_email VARCHAR(100),
    capacity_sqm DECIMAL(10,2),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Inventory batches table
CREATE TABLE IF NOT EXISTS inventory_batches (
    id INTEGER PRIMARY KEY DEFAULT nextval('inventory_batches_id_seq'),
    product_id INTEGER NOT NULL REFERENCES products(id),
    warehouse_id INTEGER REFERENCES warehouses(id),
    batch_number VARCHAR(50),
    quantity INTEGER,
    purchase_price DECIMAL(10,2), -- In Rand (R)
    selling_price DECIMAL(10,2), -- In Rand (R)
    manufacture_date DATE,
    expiry_date DATE,
    received_date DATE,
    quality_check_passed BOOLEAN DEFAULT true,
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Customers table 
CREATE TABLE IF NOT EXISTS customers (
    id INTEGER PRIMARY KEY DEFAULT nextval('customers_id_seq'),
    first_name VARCHAR(50),
    last_name VARCHAR(50),
    company_name VARCHAR(100),
    id_number VARCHAR(20), -- SA ID number
    vat_number VARCHAR(20), -- For business customers
    email VARCHAR(100),
    phone VARCHAR(15),
    alternative_phone VARCHAR(15),
    address TEXT,
    city VARCHAR(50),
    province VARCHAR(30),
    postal_code VARCHAR(10),
    country VARCHAR(50) DEFAULT 'South Africa',
    loyalty_points INTEGER DEFAULT 0,
    customer_type VARCHAR(20) DEFAULT 'Retail', -- Retail, Wholesale, Trade
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Purchases table 
CREATE TABLE IF NOT EXISTS purchases (
    id INTEGER PRIMARY KEY DEFAULT nextval('purchases_id_seq'),
    supplier_id INTEGER REFERENCES suppliers(id),
    purchase_number VARCHAR(50) UNIQUE,
    purchase_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expected_delivery_date DATE,
    actual_delivery_date DATE,
    subtotal DECIMAL(10,2), -- Before VAT
    vat_amount DECIMAL(10,2), -- 15% VAT
    total_amount DECIMAL(10,2), -- Including VAT
    status VARCHAR(20) DEFAULT 'Pending', -- Pending, Received, Cancelled
    payment_status VARCHAR(20) DEFAULT 'Unpaid',
    payment_method VARCHAR(50),
    notes TEXT,
    created_by VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Purchase items table
CREATE TABLE IF NOT EXISTS purchase_items (
    id INTEGER PRIMARY KEY DEFAULT nextval('purchase_items_id_seq'),
    purchase_id INTEGER REFERENCES purchases(id),
    product_id INTEGER REFERENCES products(id),
    quantity INTEGER,
    unit_price DECIMAL(10,2), -- Before VAT
    vat_rate DECIMAL(5,2) DEFAULT 15.00,
    vat_amount DECIMAL(10,2),
    total_price DECIMAL(10,2), -- Including VAT
    received_quantity INTEGER DEFAULT 0,
    batch_number VARCHAR(50),
    expiry_date DATE
);

-- Sales table
CREATE TABLE IF NOT EXISTS sales (
    id INTEGER PRIMARY KEY DEFAULT nextval('sales_id_seq'),
    invoice_number VARCHAR(50) UNIQUE,
    sale_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    customer_id INTEGER REFERENCES customers(id),
    customer_name VARCHAR(100), -- Denormalized for quick access
    customer_email VARCHAR(100),
    customer_phone VARCHAR(15),
    subtotal DECIMAL(10,2), -- Before VAT
    vat_amount DECIMAL(10,2), -- 15% VAT
    discount_amount DECIMAL(10,2) DEFAULT 0,
    total_amount DECIMAL(10,2), -- Including VAT
    payment_method VARCHAR(50), -- Cash, Card, EFT, SnapScan, Zapper, etc.
    payment_status VARCHAR(20) DEFAULT 'Paid',
    pos_terminal VARCHAR(50), -- Point of Sale terminal ID
    cashier VARCHAR(100),
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Sale items table
CREATE TABLE IF NOT EXISTS sale_items (
    id INTEGER PRIMARY KEY DEFAULT nextval('sale_items_id_seq'),
    sale_id INTEGER REFERENCES sales(id),
    product_id INTEGER REFERENCES products(id),
    batch_id INTEGER REFERENCES inventory_batches(id),
    quantity INTEGER,
    unit_price DECIMAL(10,2), -- Before VAT
    vat_rate DECIMAL(5,2) DEFAULT 15.00,
    vat_amount DECIMAL(10,2),
    discount_percent DECIMAL(5,2) DEFAULT 0,
    discount_amount DECIMAL(10,2) DEFAULT 0,
    total_price DECIMAL(10,2) -- Including VAT after discount
);

-- Update trigger for products
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

DROP TRIGGER IF EXISTS update_products_updated_at ON products;
CREATE TRIGGER update_products_updated_at BEFORE UPDATE
    ON products FOR EACH ROW EXECUTE PROCEDURE update_updated_at_column();

DROP TRIGGER IF EXISTS update_suppliers_updated_at ON suppliers;
CREATE TRIGGER update_suppliers_updated_at BEFORE UPDATE
    ON suppliers FOR EACH ROW EXECUTE PROCEDURE update_updated_at_column();

-- Insert sample suppliers 
INSERT INTO suppliers (name, contact_person, email, phone, alternative_phone, city, province, vat_number) VALUES
('Takealot Suppliers', 'Thabo Nkosi', 'thabo.nkosi@takealot.co.za', '+27 11 234 5678', '+27 82 123 4567', 'Johannesburg', 'Gauteng', '4123456789'),
('Makro Wholesale', 'Sarah van der Merwe', 'sarah.vdm@makro.co.za', '+27 21 876 5432', '+27 83 456 7890', 'Cape Town', 'Western Cape', '4234567890'),
('Game Stores', 'Mike Govender', 'mike.govender@game.co.za', '+27 31 345 6789', '+27 84 567 8901', 'Durban', 'KwaZulu-Natal', '4345678901'),
('Builders Warehouse', 'Jan Hendriks', 'jan.hendriks@builders.co.za', '+27 12 456 7890', '+27 81 234 5678', 'Pretoria', 'Gauteng', '4456789012'),
('Checkers Hyper', 'Linda Zulu', 'linda.zulu@checkers.co.za', '+27 41 567 8901', '+27 79 345 6789', 'Port Elizabeth', 'Eastern Cape', '4567890123');

-- Insert sample warehouses 
INSERT INTO warehouses (name, code, city, province, manager, manager_phone) VALUES
('Gauteng DC', 'JHB-01', 'Johannesburg', 'Gauteng', 'Peter Mokoena', '+27 11 123 4567'),
('Cape Town DC', 'CPT-01', 'Cape Town', 'Western Cape', 'Susan Botha', '+27 21 234 5678'),
('Durban DC', 'DBN-01', 'Durban', 'KwaZulu-Natal', 'Rajesh Patel', '+27 31 345 6789'),
('Port Elizabeth DC', 'PE-01', 'Port Elizabeth', 'Eastern Cape', 'John Williams', '+27 41 456 7890'),
('Bloemfontein DC', 'BFN-01', 'Bloemfontein', 'Free State', 'Anna Steyn', '+27 51 567 8901');

-- Insert sample customers 
INSERT INTO customers (first_name, last_name, email, phone, city, province, customer_type) VALUES
('Thabo', 'Mbeki', 'thabo.mbeki@example.co.za', '+27 82 345 6789', 'Johannesburg', 'Gauteng', 'Retail'),
('Nelson', 'Mandela', 'nelson.mandela@example.co.za', '+27 83 456 7890', 'Qunu', 'Eastern Cape', 'Retail'),
('Cyril', 'Ramaphosa', 'cyril.ramaphosa@example.co.za', '+27 84 567 8901', 'Johannesburg', 'Gauteng', 'Wholesale'),
('Patricia', 'de Lille', 'patricia.delille@example.co.za', '+27 21 678 9012', 'Cape Town', 'Western Cape', 'Trade'),
('Herman', 'Mashaba', 'herman.mashaba@example.co.za', '+27 11 789 0123', 'Johannesburg', 'Gauteng', 'Wholesale');

-- Insert sample products 
INSERT INTO products (name, sku, category, price, cost, quantity, reorder_level, supplier_id, vat_rate, barcode) VALUES
('Samsung Galaxy S23', 'SAM-S23', 'Electronics', 18999.99, 15000.00, 50, 10, 1, 15.00, '6001234567890'),
('Apple iPhone 14', 'APP-IP14', 'Electronics', 21999.99, 17500.00, 30, 5, 1, 15.00, '6001234567891'),
('Hisense 55" 4K TV', 'HIS-55TV', 'Electronics', 8999.99, 6500.00, 25, 5, 3, 15.00, '6001234567892'),
('Dettol Disinfectant', 'DET-1L', 'Household', 89.99, 45.00, 200, 50, 2, 15.00, '6001234567893'),
('Sunlight Dish Soap', 'SUN-500ML', 'Household', 29.99, 12.00, 500, 100, 4, 15.00, '6001234567894'),
('Simba Chips - Pack of 10', 'SIM-10PK', 'Groceries', 89.99, 45.00, 300, 50, 5, 15.00, '6001234567895'),
('Castle Lager - 6 Pack', 'CAS-6PK', 'Beverages', 119.99, 70.00, 150, 30, 2, 15.00, '6001234567896'),
('KOO Baked Beans - 6 Pack', 'KOO-6PK', 'Groceries', 129.99, 75.00, 200, 40, 5, 15.00, '6001234567897'),
('Black Label - 1L', 'BLK-1L', 'Beverages', 22.99, 12.00, 1000, 200, 2, 15.00, '6001234567898'),
('Nando''s Peri-Peri Sauce', 'NAN-250ML', 'Groceries', 39.99, 18.00, 400, 80, 5, 15.00, '6001234567899');

-- Insert inventory batches
INSERT INTO inventory_batches (product_id, warehouse_id, batch_number, quantity, purchase_price, selling_price, manufacture_date, expiry_date, received_date) VALUES
(1, 1, 'B2024-001', 50, 15000.00, 18999.99, '2024-01-15', '2026-01-14', '2024-01-20'),
(2, 1, 'B2024-002', 30, 17500.00, 21999.99, '2024-02-01', '2026-01-31', '2024-02-05'),
(3, 2, 'B2024-003', 25, 6500.00, 8999.99, '2024-01-10', '2027-01-09', '2024-01-15'),
(4, 3, 'B2024-004', 200, 45.00, 89.99, '2024-03-01', '2025-03-01', '2024-03-05'),
(5, 4, 'B2024-005', 500, 12.00, 29.99, '2024-02-15', '2025-02-14', '2024-02-20');

-- Insert sample sales 
INSERT INTO sales (invoice_number, customer_id, customer_name, customer_email, customer_phone, subtotal, vat_amount, total_amount, payment_method, pos_terminal, cashier) VALUES
('INV-2024-001', 1, 'Thabo Mbeki', 'thabo.mbeki@example.co.za', '+27 82 345 6789', 1729.56, 259.43, 1989.99, 'Card', 'POS-01', 'John Doe'),
('INV-2024-002', 3, 'Cyril Ramaphosa', 'cyril.ramaphosa@example.co.za', '+27 84 567 8901', 7826.08, 1173.91, 8999.99, 'EFT', 'POS-02', 'Jane Smith'),
('INV-2024-003', 2, 'Nelson Mandela', 'nelson.mandela@example.co.za', '+27 83 456 7890', 104.34, 15.65, 119.99, 'SnapScan', 'POS-03', 'Bob Johnson'),
('INV-2024-004', 4, 'Patricia de Lille', 'patricia.delille@example.co.za', '+27 21 678 9012', 78.25, 11.74, 89.99, 'Zapper', 'POS-01', 'John Doe'),
('INV-2024-005', 5, 'Herman Mashaba', 'herman.mashaba@example.co.za', '+27 11 789 0123', 19130.42, 2869.57, 21999.99, 'Card', 'POS-02', 'Jane Smith');

-- Insert sample sale items
INSERT INTO sale_items (sale_id, product_id, quantity, unit_price, vat_rate, vat_amount, total_price) VALUES
(1, 7, 1, 119.99, 15.00, 15.65, 119.99), -- Castle Lager
(1, 8, 1, 129.99, 15.00, 16.96, 129.99), -- KOO Beans
(1, 10, 1, 39.99, 15.00, 5.22, 39.99), -- Nando's Sauce
(2, 3, 1, 8999.99, 15.00, 1173.91, 8999.99), -- Hisense TV
(3, 7, 1, 119.99, 15.00, 15.65, 119.99), -- Castle Lager
(4, 6, 1, 89.99, 15.00, 11.74, 89.99), -- Simba Chips
(5, 2, 1, 21999.99, 15.00, 2869.57, 21999.99); -- iPhone 14

-- Create indexes for better performance
CREATE INDEX idx_products_category ON products(category);
CREATE INDEX idx_products_supplier ON products(supplier_id);
CREATE INDEX idx_sales_customer ON sales(customer_id);
CREATE INDEX idx_sales_date ON sales(sale_date);
CREATE INDEX idx_inventory_batches_product ON inventory_batches(product_id);
CREATE INDEX idx_inventory_batches_expiry ON inventory_batches(expiry_date);
CREATE INDEX idx_customers_province ON customers(province);
CREATE INDEX idx_customers_city ON customers(city);
CREATE INDEX idx_suppliers_province ON suppliers(province);

-- Create views for common queries
CREATE VIEW low_stock_view AS
SELECT p.id, p.name, p.sku, p.category, p.quantity, p.reorder_level,
       s.name as supplier_name, s.phone as supplier_phone
FROM products p
LEFT JOIN suppliers s ON p.supplier_id = s.id
WHERE p.quantity <= p.reorder_level;

CREATE VIEW daily_sales_summary AS
SELECT DATE(sale_date) as sale_day,
       COUNT(*) as transaction_count,
       SUM(total_amount) as total_sales,
       AVG(total_amount) as average_sale
FROM sales
GROUP BY DATE(sale_date)
ORDER BY sale_day DESC;

CREATE VIEW sales_by_province AS
SELECT c.province,
       COUNT(*) as transaction_count,
       SUM(s.total_amount) as total_sales
FROM sales s
JOIN customers c ON s.customer_id = c.id
GROUP BY c.province
ORDER BY total_sales DESC;