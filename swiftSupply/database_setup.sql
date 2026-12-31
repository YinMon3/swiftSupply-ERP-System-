-- =========================================================================
-- Smart Logistics & Supply Chain System - Complete Database Setup Script
-- Database: MySQL 8.x / 9.x
-- =========================================================================

CREATE DATABASE IF NOT EXISTS swift_supply_db;
USE swift_supply_db;

-- -------------------------------------------------------------------------
-- 1. Dropping existing tables if any (order of drop is important due to FKs)
-- -------------------------------------------------------------------------
DROP TABLE IF EXISTS STOCK_ALERT;
DROP TABLE IF EXISTS SUPPLIER_PRODUCT;
DROP TABLE IF EXISTS SUPPLIER;
DROP TABLE IF EXISTS SHIPMENT;
DROP TABLE IF EXISTS ORDER_DETAIL;
DROP TABLE IF EXISTS `ORDER`;
DROP TABLE IF EXISTS INVENTORY;
DROP TABLE IF EXISTS WAREHOUSE;
DROP TABLE IF EXISTS PRODUCT;
DROP TABLE IF EXISTS EMPLOYEE;
DROP TABLE IF EXISTS CUSTOMER;
DROP TABLE IF EXISTS ADMIN;
DROP PROCEDURE IF EXISTS sp_transfer_stock;
DROP PROCEDURE IF EXISTS sp_get_supplier_comparison;

-- -------------------------------------------------------------------------
-- 2. Table Structures
-- -------------------------------------------------------------------------

-- Table ADMIN
CREATE TABLE ADMIN (
    AdminID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(100) NOT NULL,
    Email VARCHAR(100) UNIQUE NOT NULL,
    Password VARCHAR(255) NOT NULL
);

-- Table CUSTOMER
CREATE TABLE CUSTOMER (
    CustomerID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(100) NOT NULL,
    Phone VARCHAR(20) NOT NULL,
    Address TEXT NOT NULL,
    Email VARCHAR(100) UNIQUE NOT NULL,
    Password VARCHAR(255)
);

-- Table EMPLOYEE
CREATE TABLE EMPLOYEE (
    EmployeeID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(100) NOT NULL,
    Role VARCHAR(50) NOT NULL,
    Phone VARCHAR(20) NOT NULL,
    Email VARCHAR(100) UNIQUE NOT NULL,
    Password VARCHAR(255)
);

-- Table PRODUCT
CREATE TABLE PRODUCT (
    ProductID INT AUTO_INCREMENT PRIMARY KEY,
    ProductName VARCHAR(150) NOT NULL,
    Category VARCHAR(100) NOT NULL,
    UnitPrice DECIMAL(10, 2) NOT NULL,
    Description TEXT,
    ImagePath VARCHAR(255)
);

-- Table WAREHOUSE
CREATE TABLE WAREHOUSE (
    WarehouseID INT AUTO_INCREMENT PRIMARY KEY,
    WarehouseName VARCHAR(150) NOT NULL,
    Location VARCHAR(255) NOT NULL,
    Capacity INT NOT NULL CHECK (Capacity > 0)
);

-- Table INVENTORY
CREATE TABLE INVENTORY (
    InventoryID INT AUTO_INCREMENT PRIMARY KEY,
    ProductID INT NOT NULL,
    WarehouseID INT NOT NULL,
    Quantity INT NOT NULL CHECK (Quantity >= 0),
    ReorderLevel INT NOT NULL CHECK (ReorderLevel >= 0),
    FOREIGN KEY (ProductID) REFERENCES PRODUCT(ProductID) ON DELETE CASCADE,
    FOREIGN KEY (WarehouseID) REFERENCES WAREHOUSE(WarehouseID) ON DELETE CASCADE,
    UNIQUE KEY idx_prod_wh (ProductID, WarehouseID)
);

-- Table ORDER
CREATE TABLE `ORDER` (
    OrderID INT AUTO_INCREMENT PRIMARY KEY,
    OrderDate DATE NOT NULL,
    Status VARCHAR(50) NOT NULL,
    CustomerID INT,
    FOREIGN KEY (CustomerID) REFERENCES CUSTOMER(CustomerID) ON DELETE SET NULL
);

-- Table ORDER_DETAIL
CREATE TABLE ORDER_DETAIL (
    OrderID INT NOT NULL,
    ProductID INT NOT NULL,
    Quantity INT NOT NULL CHECK (Quantity > 0),
    PRIMARY KEY (OrderID, ProductID),
    FOREIGN KEY (OrderID) REFERENCES `ORDER`(OrderID) ON DELETE CASCADE,
    FOREIGN KEY (ProductID) REFERENCES PRODUCT(ProductID) ON DELETE RESTRICT
);

-- Table SHIPMENT
CREATE TABLE SHIPMENT (
    ShipmentID INT AUTO_INCREMENT PRIMARY KEY,
    ShipDate DATE NOT NULL,
    Status VARCHAR(50) NOT NULL,
    EmployeeID INT,
    OrderID INT,
    FOREIGN KEY (EmployeeID) REFERENCES EMPLOYEE(EmployeeID) ON DELETE SET NULL,
    FOREIGN KEY (OrderID) REFERENCES `ORDER`(OrderID) ON DELETE CASCADE
);

-- Table SUPPLIER
CREATE TABLE SUPPLIER (
    SupplierID INT AUTO_INCREMENT PRIMARY KEY,
    SupplierName VARCHAR(150) NOT NULL,
    ContactName VARCHAR(100),
    Phone VARCHAR(20),
    Email VARCHAR(100),
    Address TEXT
);

-- Table SUPPLIER_PRODUCT
CREATE TABLE SUPPLIER_PRODUCT (
    SupplierID INT NOT NULL,
    ProductID INT NOT NULL,
    SupplyPrice DECIMAL(10, 2) NOT NULL,
    LeadTime VARCHAR(50) NOT NULL,
    PRIMARY KEY (SupplierID, ProductID),
    FOREIGN KEY (SupplierID) REFERENCES SUPPLIER(SupplierID) ON DELETE CASCADE,
    FOREIGN KEY (ProductID) REFERENCES PRODUCT(ProductID) ON DELETE CASCADE
);

-- Audit Table for Low Stock Alerts (used by Trigger)
CREATE TABLE STOCK_ALERT (
    AlertID INT AUTO_INCREMENT PRIMARY KEY,
    ProductID INT NOT NULL,
    WarehouseID INT NOT NULL,
    AlertDate TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CurrentQuantity INT NOT NULL,
    ReorderLevel INT NOT NULL,
    Status VARCHAR(50) DEFAULT 'ACTIVE',
    FOREIGN KEY (ProductID) REFERENCES PRODUCT(ProductID) ON DELETE CASCADE,
    FOREIGN KEY (WarehouseID) REFERENCES WAREHOUSE(WarehouseID) ON DELETE CASCADE
);

-- -------------------------------------------------------------------------
-- 3. Database Triggers
-- -------------------------------------------------------------------------

DELIMITER $$

-- Trigger: Automatically audit and alert when inventory levels fall below reorder limit
CREATE TRIGGER trg_check_low_stock
AFTER UPDATE ON INVENTORY
FOR EACH ROW
BEGIN
    -- If quantity is updated and falls below the reorder level, log it
    IF NEW.Quantity <= NEW.ReorderLevel THEN
        -- Check if an active alert already exists to prevent duplicate notifications
        IF NOT EXISTS (
            SELECT 1 FROM STOCK_ALERT 
            WHERE ProductID = NEW.ProductID 
              AND WarehouseID = NEW.WarehouseID 
              AND Status = 'ACTIVE'
        ) THEN
            INSERT INTO STOCK_ALERT (ProductID, WarehouseID, CurrentQuantity, ReorderLevel, Status)
            VALUES (NEW.ProductID, NEW.WarehouseID, NEW.Quantity, NEW.ReorderLevel, 'ACTIVE');
        END IF;
    ELSE
        -- If stock is replenished above reorder level, resolve existing active alerts
        UPDATE STOCK_ALERT 
        SET Status = 'RESOLVED'
        WHERE ProductID = NEW.ProductID 
          AND WarehouseID = NEW.WarehouseID 
          AND Status = 'ACTIVE';
    END IF;
END$$

DELIMITER ;

-- -------------------------------------------------------------------------
-- 4. Stored Procedures
-- -------------------------------------------------------------------------

DELIMITER $$

-- Procedure: Handles safe transactional stock transfers between warehouses
CREATE PROCEDURE sp_transfer_stock (
    IN p_ProductId INT,
    IN p_FromWarehouseId INT,
    IN p_ToWarehouseId INT,
    IN p_Quantity INT,
    OUT p_Success BOOLEAN
)
BEGIN
    DECLARE v_CurrentStock INT DEFAULT 0;
    
    START TRANSACTION;
    
    -- Check stock in source warehouse
    SELECT Quantity INTO v_CurrentStock 
    FROM INVENTORY 
    WHERE ProductID = p_ProductId AND WarehouseID = p_FromWarehouseId;
    
    IF v_CurrentStock >= p_Quantity THEN
        -- Deduct from source warehouse
        UPDATE INVENTORY 
        SET Quantity = Quantity - p_Quantity
        WHERE ProductID = p_ProductId AND WarehouseID = p_FromWarehouseId;
        
        -- Add or Insert into target warehouse
        IF EXISTS (SELECT 1 FROM INVENTORY WHERE ProductID = p_ProductId AND WarehouseID = p_ToWarehouseId) THEN
            UPDATE INVENTORY 
            SET Quantity = Quantity + p_Quantity
            WHERE ProductID = p_ProductId AND WarehouseID = p_ToWarehouseId;
        ELSE
            INSERT INTO INVENTORY (ProductID, WarehouseID, Quantity, ReorderLevel)
            VALUES (p_ProductId, p_ToWarehouseId, p_Quantity, 20);
        END IF;
        
        SET p_Success = TRUE;
        COMMIT;
    ELSE
        SET p_Success = FALSE;
        ROLLBACK;
    END IF;
END$$

-- Procedure: Get supply analysis comparisons for a product
CREATE PROCEDURE sp_get_supplier_comparison (
    IN p_ProductId INT
)
BEGIN
    SELECT 
        p.ProductName,
        s.SupplierName,
        sp.SupplyPrice,
        sp.LeadTime,
        p.UnitPrice AS RetailPrice,
        (p.UnitPrice - sp.SupplyPrice) AS MarginProfit
    FROM SUPPLIER_PRODUCT sp
    JOIN PRODUCT p ON sp.ProductID = p.ProductID
    JOIN SUPPLIER s ON sp.SupplierID = s.SupplierID
    WHERE sp.ProductID = p_ProductId
    ORDER BY sp.SupplyPrice ASC;
END$$

DELIMITER ;

-- -------------------------------------------------------------------------
-- 5. Seeding Initial Data
-- -------------------------------------------------------------------------

-- Seeding ADMIN
INSERT INTO ADMIN (Name, Email, Password) VALUES 
('Admin User', 'admin@gmail.com', 'admin123!');

-- Seeding CUSTOMER
INSERT INTO CUSTOMER (Name, Phone, Address, Email, Password) VALUES 
('Nandar', '09555666777', 'No. 123, Pyay Road, Kamayut, Yangon', 'customer@gmail.com', 'cust1234!'),
('Sithu', '09444555666', 'No. 45, 19th Street, Latha, Yangon', 'sithu@gmail.com', 'cust1234!');

-- Seeding EMPLOYEE
INSERT INTO EMPLOYEE (Name, Role, Phone, Email, Password) VALUES 
('Ma Win', 'Inventory Manager', '09777333444', 'win@gmail.com', 'emp1234!'),
('Ko Aung', 'Delivery Dispatcher', '09777555666', 'aung@gmail.com', 'emp1234!');

-- Seeding WAREHOUSE
INSERT INTO WAREHOUSE (WarehouseName, Location, Capacity) VALUES 
('Yangon Main Warehouse', 'Hlaing Tharyar Industrial Zone, Yangon', 10000),
('Mandalay Logistics Hub', 'Industrial Zone 1, Mandalay', 5000);

-- Seeding SUPPLIER
INSERT INTO SUPPLIER (SupplierName, ContactName, Phone, Email, Address) VALUES 
('Golden Land Trading', 'U Ba', '0911122233', 'ba@goldenland.com', 'Yangon'),
('Apex Supply Co.', 'Daw Hla', '0922233344', 'hla@apex.com', 'Mandalay');

-- Seeding PRODUCT
INSERT INTO PRODUCT (ProductName, Category, UnitPrice, Description, ImagePath) VALUES 
('Tote bag', 'bag', 35000.00, 'Tote bag high quality product for daily use. Beautifully designed.', '/images/bag/toteBag.jpg'),
('Shoulder bag', 'bag', 40000.00, 'Shoulder bag high quality product for daily use. Beautifully designed.', '/images/bag/ShoulderBag.jpg'),
('Satchel bag', 'bag', 45000.00, 'Satchel bag high quality product for daily use. Beautifully designed.', '/images/bag/SatchelBag.jpg'),
('Hobo bag', 'bag', 35000.00, 'Hobo bag high quality product for daily use. Beautifully designed.', '/images/bag/hoboBag.jpg'),
('Backpack Purse', 'bag', 40000.00, 'Backpack Purse high quality product for daily use. Beautifully designed.', '/images/bag/Backpack.jpg'),
('Crossbody bag', 'bag', 25000.00, 'Crossbody bag high quality product for daily use. Beautifully designed.', '/images/bag/Crossbodybag.jpg'),
('Bucket bag', 'bag', 35000.00, 'Bucket bag high quality product for daily use. Beautifully designed.', '/images/bag/Bucketbag.jpg'),
('Duffel bag', 'bag', 55000.00, 'Duffel bag high quality product for daily use. Beautifully designed.', '/images/bag/Duffel bag.jpg'),
('Wristlet bag', 'bag', 15000.00, 'Wristlet bag high quality product for daily use. Beautifully designed.', '/images/bag/Wristlet bag.jpg'),
('Clutch bag', 'bag', 35000.00, 'Clutch bag high quality product for daily use. Beautifully designed.', '/images/bag/Clutch bag.jpg'),

('Pure Hyaluronic Acid serum', 'cosmetics', 50000.00, 'Pure Hyaluronic Acid serum high quality product for daily use. Beautifully designed.', '/images/cosmetics/Pure Hyaluronic Acid serum.jpg'),
('Hair Color', 'cosmetics', 30000.00, 'Hair Color high quality product for daily use. Beautifully designed.', '/images/cosmetics/Hair Color.jpg'),
('Firming Night moisturizer', 'cosmetics', 55000.00, 'Firming Night moisturizer high quality product for daily use. Beautifully designed.', '/images/cosmetics/Firming Night moisturizer.jpg'),
('Fine flower Toner', 'cosmetics', 40000.00, 'Fine flower Toner high quality product for daily use. Beautifully designed.', '/images/cosmetics/Fine flower Toner.jpg'),
('Hair Shampoo', 'cosmetics', 23000.00, 'Hair Shampoo high quality product for daily use. Beautifully designed.', '/images/cosmetics/Hair Shampoo.jpg'),
('Eyeshadow Palette', 'cosmetics', 34000.00, 'Eyeshadow Palette high quality product for daily use. Beautifully designed.', '/images/cosmetics/Eyeshadow Palette.jpg'),
('Precision Liquid Eyeliner', 'cosmetics', 25000.00, 'Precision Liquid Eyeliner high quality product for daily use. Beautifully designed.', '/images/cosmetics/Precision Liquid Eyeliner.jpg'),
('Mascara', 'cosmetics', 22000.00, 'Mascara high quality product for daily use. Beautifully designed.', '/images/cosmetics/Mascara.jpg'),
('Setting Mist', 'cosmetics', 35000.00, 'Setting Mist high quality product for daily use. Beautifully designed.', '/images/cosmetics/Setting Mist.jpg'),
('Le Blush', 'cosmetics', 25000.00, 'Le Blush high quality product for daily use. Beautifully designed.', '/images/cosmetics/Le Blush.jpg'),
('Fresh Wear Foundation', 'cosmetics', 50000.00, 'Fresh Wear Foundation high quality product for daily use. Beautifully designed.', '/images/cosmetics/Fresh Wear Foundation.jpg'),
('Matte Lipstick', 'cosmetics', 30000.00, 'Matte Lipstick high quality product for daily use. Beautifully designed.', '/images/cosmetics/Matte Lipstick.jpg'),

('Foldable Phone Holder', 'electronic&accessories', 35000.00, 'Foldable Phone Holder high quality product. Beautifully designed.', '/images/electronic&accessories/Foldable Phone Holder.jpg'),
('Wireless Earbuds', 'electronic&accessories', 80000.00, 'Wireless Earbuds high quality product. Beautifully designed.', '/images/electronic&accessories/Wireless Earbuds.jpg'),
('USB Drive', 'electronic&accessories', 25000.00, 'USB Drive high quality product. Beautifully designed.', '/images/electronic&accessories/USB Drive.jpg'),
('Wireless Mouse', 'electronic&accessories', 15000.00, 'Wireless Mouse high quality product. Beautifully designed.', '/images/electronic&accessories/Wireless Mouse.jpg'),
('3D Silicone Phone Cases', 'electronic&accessories', 15000.00, '3D Silicone Phone Cases high quality product. Beautifully designed.', '/images/electronic&accessories/3D Silicone Phone Cases.jpg'),
('G-shape LED Light', 'electronic&accessories', 35000.00, 'G-shape LED Light high quality product. Beautifully designed.', '/images/electronic&accessories/G-shape LED Light.jpg'),
('Laptop Stand', 'electronic&accessories', 25000.00, 'Laptop Stand high quality product. Beautifully designed.', '/images/electronic&accessories/Laptop Stand.jpg'),
('Stylus Pen', 'electronic&accessories', 20000.00, 'Stylus Pen high quality product. Beautifully designed.', '/images/electronic&accessories/Stylus Pen.jpg'),
('Webcam', 'electronic&accessories', 50000.00, 'Webcam high quality product. Beautifully designed.', '/images/electronic&accessories/Webcam.jpg'),
('Bluetooth speaker with microphones', 'electronic&accessories', 55000.00, 'Bluetooth speaker with microphones high quality. Beautifully designed.', '/images/electronic&accessories/Bluetooth speaker with microphones.jpg'),
('LEG Ring Light', 'electronic&accessories', 25000.00, 'LEG Ring Light high quality product. Beautifully designed.', '/images/electronic&accessories/LEG Ring Light.jpg');

-- Seeding INVENTORY (quantities vary, some set as LOW STOCK for demo)
-- Yangon Warehouse (ID 1) & Mandalay Warehouse (ID 2)
INSERT INTO INVENTORY (ProductID, WarehouseID, Quantity, ReorderLevel) VALUES 
(1, 1, 150, 40), (1, 2, 80, 25),
(2, 1, 15, 40),  (2, 2, 10, 25), -- Low Stock Alert Triggered!
(3, 1, 100, 40), (3, 2, 80, 25),
(4, 1, 120, 40), (4, 2, 90, 25),
(5, 1, 150, 40), (5, 2, 80, 25),
(6, 1, 15, 40),  (6, 2, 10, 25), -- Low Stock Alert Triggered!
(7, 1, 100, 40), (7, 2, 80, 25),
(8, 1, 120, 40), (8, 2, 90, 25),
(9, 1, 150, 40), (9, 2, 80, 25),
(10, 1, 15, 40), (10, 2, 10, 25), -- Low Stock Alert Triggered!
(11, 1, 100, 40), (11, 2, 80, 25),
(12, 1, 120, 40), (12, 2, 90, 25),
(13, 1, 150, 40), (13, 2, 80, 25),
(14, 1, 15, 40),  (14, 2, 10, 25), -- Low Stock Alert Triggered!
(15, 1, 100, 40), (15, 2, 80, 25),
(16, 1, 120, 40), (16, 2, 90, 25),
(17, 1, 150, 40), (17, 2, 80, 25),
(18, 1, 15, 40),  (18, 2, 10, 25), -- Low Stock Alert Triggered!
(19, 1, 100, 40), (19, 2, 80, 25),
(20, 1, 120, 40), (20, 2, 90, 25),
(21, 1, 150, 40), (21, 2, 80, 25),
(22, 1, 15, 40),  (22, 2, 10, 25), -- Low Stock Alert Triggered!
(23, 1, 100, 40), (23, 2, 80, 25),
(24, 1, 120, 40), (24, 2, 90, 25),
(25, 1, 150, 40), (25, 2, 80, 25),
(26, 1, 15, 40),  (26, 2, 10, 25), -- Low Stock Alert Triggered!
(27, 1, 100, 40), (27, 2, 80, 25),
(28, 1, 120, 40), (28, 2, 90, 25),
(29, 1, 150, 40), (29, 2, 80, 25),
(30, 1, 15, 40),  (30, 2, 10, 25), -- Low Stock Alert Triggered!
(31, 1, 100, 40), (31, 2, 80, 25),
(32, 1, 120, 40), (32, 2, 90, 25),
(33, 1, 150, 40), (33, 2, 80, 25);

-- Seeding SUPPLIER_PRODUCT (Supply prices are ~ 70-80% of UnitPrice)
INSERT INTO SUPPLIER_PRODUCT (SupplierID, ProductID, SupplyPrice, LeadTime) VALUES 
(1, 1, 26250.00, '3 Days'), (2, 1, 27300.00, '5 Days'),
(1, 2, 30000.00, '3 Days'), (2, 2, 31200.00, '5 Days'),
(1, 3, 33750.00, '3 Days'), (2, 3, 35100.00, '5 Days'),
(1, 4, 26250.00, '3 Days'), (2, 4, 27300.00, '5 Days'),
(1, 5, 30000.00, '3 Days'), (2, 5, 31200.00, '5 Days'),
(1, 6, 18750.00, '3 Days'), (2, 6, 19500.00, '5 Days'),
(1, 7, 26250.00, '3 Days'), (2, 7, 27300.00, '5 Days'),
(1, 8, 41250.00, '3 Days'), (2, 8, 42900.00, '5 Days'),
(1, 9, 11250.00, '3 Days'), (2, 9, 11700.00, '5 Days'),
(1, 10, 26250.00, '3 Days'), (2, 10, 27300.00, '5 Days'),
(1, 11, 37500.00, '3 Days'), (2, 11, 39000.00, '5 Days'),
(1, 12, 22500.00, '3 Days'), (2, 12, 23400.00, '5 Days'),
(1, 13, 41250.00, '3 Days'), (2, 13, 42900.00, '5 Days'),
(1, 14, 30000.00, '3 Days'), (2, 14, 31200.00, '5 Days'),
(1, 15, 17250.00, '3 Days'), (2, 15, 17940.00, '5 Days'),
(1, 16, 25500.00, '3 Days'), (2, 16, 26520.00, '5 Days'),
(1, 17, 18750.00, '3 Days'), (2, 17, 19500.00, '5 Days'),
(1, 18, 16500.00, '3 Days'), (2, 18, 17160.00, '5 Days'),
(1, 19, 26250.00, '3 Days'), (2, 19, 27300.00, '5 Days'),
(1, 20, 18750.00, '3 Days'), (2, 20, 19500.00, '5 Days'),
(1, 21, 37500.00, '3 Days'), (2, 21, 39000.00, '5 Days'),
(1, 22, 22500.00, '3 Days'), (2, 22, 23400.00, '5 Days'),
(1, 23, 26250.00, '3 Days'), (2, 23, 27300.00, '5 Days'),
(1, 24, 60000.00, '3 Days'), (2, 24, 62400.00, '5 Days'),
(1, 25, 18750.00, '3 Days'), (2, 25, 19500.00, '5 Days'),
(1, 26, 11250.00, '3 Days'), (2, 26, 11700.00, '5 Days'),
(1, 27, 11250.00, '3 Days'), (2, 27, 11700.00, '5 Days'),
(1, 28, 26250.00, '3 Days'), (2, 28, 27300.00, '5 Days'),
(1, 29, 18750.00, '3 Days'), (2, 29, 19500.00, '5 Days'),
(1, 30, 15000.00, '3 Days'), (2, 30, 15600.00, '5 Days'),
(1, 31, 37500.00, '3 Days'), (2, 31, 39000.00, '5 Days'),
(1, 32, 41250.00, '3 Days'), (2, 32, 42900.00, '5 Days'),
(1, 33, 18750.00, '3 Days'), (2, 33, 19500.00, '5 Days');
