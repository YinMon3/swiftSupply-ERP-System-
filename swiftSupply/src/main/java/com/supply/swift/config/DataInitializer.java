package com.supply.swift.config;

import com.supply.swift.model.*;
import com.supply.swift.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private SupplierProductRepository supplierProductRepository;

    private final org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder passwordEncoder = 
            new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();

    @Override
    public void run(String... args) throws Exception {
        // 1. Seed Default Admin
        if (adminRepository.count() == 0) {
            adminRepository.save(new Admin("Admin User", "admin@gmail.com", passwordEncoder.encode("admin123!")));
        }

        // 2. Seed Default Employees
        if (employeeRepository.count() == 0) {
            employeeRepository.save(new Employee("Ko Kyaw", "Inventory Manager", "09777111222", "employee@gmail.com", passwordEncoder.encode("emp1234!")));
            employeeRepository.save(new Employee("Ma Win", "Inventory Manager", "09777333444", "win@gmail.com", passwordEncoder.encode("emp1234!")));
            employeeRepository.save(new Employee("Ko Aung", "Delivery Dispatcher", "09777555666", "aung@gmail.com", passwordEncoder.encode("emp1234!")));
        }

        // 3. Seed Default Customers
        if (customerRepository.count() == 0) {
            customerRepository.save(new Customer("Nandar", "09555666777", "No. 123, Pyay Road, Kamayut, Yangon", "customer@gmail.com", passwordEncoder.encode("cust1234!")));
            customerRepository.save(new Customer("Sithu", "09444555666", "No. 45, 19th Street, Latha, Yangon", "sithu@gmail.com", passwordEncoder.encode("cust1234!")));
        }

        // 4. Seed Warehouses
        List<Warehouse> warehouses = new ArrayList<>();
        if (warehouseRepository.count() == 0) {
            warehouses.add(warehouseRepository.save(new Warehouse("Yangon Main Warehouse", "Hlaing Tharyar Industrial Zone, Yangon", 10000)));
            warehouses.add(warehouseRepository.save(new Warehouse("Mandalay Logistics Hub", "Industrial Zone 1, Mandalay", 5000)));
        } else {
            warehouses = warehouseRepository.findAll();
        }

        // 5. Seed Suppliers
        List<Supplier> suppliers = new ArrayList<>();
        if (supplierRepository.count() == 0) {
            suppliers.add(supplierRepository.save(new Supplier("Golden Land Trading", "U Ba", "0911122233", "ba@goldenland.com", "Yangon")));
            suppliers.add(supplierRepository.save(new Supplier("Apex Supply Co.", "Daw Hla", "0922233344", "hla@apex.com", "Mandalay")));
        } else {
            suppliers = supplierRepository.findAll();
        }

        // 6. Seed Products
        if (productRepository.count() == 0) {
            List<ProductSeedData> seedList = getProductSeedDataList();
            Warehouse yangonWh = warehouses.get(0);
            Warehouse mandalayWh = warehouses.size() > 1 ? warehouses.get(1) : yangonWh;

            Supplier goldenSupplier = suppliers.get(0);
            Supplier apexSupplier = suppliers.size() > 1 ? suppliers.get(1) : goldenSupplier;

            int count = 0;
            for (ProductSeedData seed : seedList) {
                Product product = new Product(
                        seed.name,
                        seed.category,
                        BigDecimal.valueOf(seed.price),
                        seed.name + " high quality product for daily use. Beautifully designed.",
                        seed.imagePath
                );
                product = productRepository.save(product);

                // 7. Seed Inventories (with realistic, varying quantities & low stock alerts)
                int qtyYangon = 100 + (count % 3) * 50;
                int qtyMandalay = 30 + (count % 4) * 15;
                int reorderLvl = 40;

                // Let's create some low stock items intentionally for demo
                if (count % 7 == 0) {
                    qtyYangon = 15; // Low stock (<= 40)
                    qtyMandalay = 10;
                }

                inventoryRepository.save(new Inventory(product, yangonWh, qtyYangon, reorderLvl));
                inventoryRepository.save(new Inventory(product, mandalayWh, qtyMandalay, 25));

                // 8. Seed SupplierProduct mappings (SupplyPrice ~ 70-80% of UnitPrice)
                BigDecimal supplyPriceGolden = product.getUnitPrice().multiply(BigDecimal.valueOf(0.75));
                BigDecimal supplyPriceApex = product.getUnitPrice().multiply(BigDecimal.valueOf(0.78));

                supplierProductRepository.save(new SupplierProduct(goldenSupplier, product, supplyPriceGolden, "3 Days"));
                supplierProductRepository.save(new SupplierProduct(apexSupplier, product, supplyPriceApex, "5 Days"));

                count++;
            }
        }
    }

    private static class ProductSeedData {
        String name;
        String category;
        double price;
        String imagePath;

        ProductSeedData(String name, String category, double price, String imagePath) {
            this.name = name;
            this.category = category;
            this.price = price;
            this.imagePath = imagePath;
        }
    }

    private List<ProductSeedData> getProductSeedDataList() {
        List<ProductSeedData> list = new ArrayList<>();
        
        // Category: bag
        list.add(new ProductSeedData("Tote bag", "bag", 35000, "/images/bag/toteBag.jpg"));
        list.add(new ProductSeedData("Shoulder bag", "bag", 40000, "/images/bag/ShoulderBag.jpg"));
        list.add(new ProductSeedData("Satchel bag", "bag", 45000, "/images/bag/SatchelBag.jpg"));
        list.add(new ProductSeedData("Hobo bag", "bag", 35000, "/images/bag/hoboBag.jpg"));
        list.add(new ProductSeedData("Backpack Purse", "bag", 40000, "/images/bag/Backpack.jpg"));
        list.add(new ProductSeedData("Crossbody bag", "bag", 25000, "/images/bag/Crossbodybag.jpg"));
        list.add(new ProductSeedData("Bucket bag", "bag", 35000, "/images/bag/Bucketbag.jpg"));
        list.add(new ProductSeedData("Duffel bag", "bag", 55000, "/images/bag/Duffel bag.jpg"));
        list.add(new ProductSeedData("Wristlet bag", "bag", 15000, "/images/bag/Wristlet bag.jpg"));
        list.add(new ProductSeedData("Clutch bag", "bag", 35000, "/images/bag/Clutch bag.jpg"));

        // Category: cosmetics
        list.add(new ProductSeedData("Pure Hyaluronic Acid serum", "cosmetics", 50000, "/images/cosmetics/Pure Hyaluronic Acid serum.jpg"));
        list.add(new ProductSeedData("Hair Color", "cosmetics", 30000, "/images/cosmetics/Hair Color.jpg"));
        list.add(new ProductSeedData("Firming Night moisturizer", "cosmetics", 55000, "/images/cosmetics/Firming Night moisturizer.jpg"));
        list.add(new ProductSeedData("Fine flower Toner", "cosmetics", 40000, "/images/cosmetics/Fine flower Toner.jpg"));
        list.add(new ProductSeedData("Hair Shampoo", "cosmetics", 23000, "/images/cosmetics/Hair Shampoo.jpg"));
        list.add(new ProductSeedData("Eyeshadow Palette", "cosmetics", 34000, "/images/cosmetics/Eyeshadow Palette.jpg"));
        list.add(new ProductSeedData("Precision Liquid Eyeliner", "cosmetics", 25000, "/images/cosmetics/Precision Liquid Eyeliner.jpg"));
        list.add(new ProductSeedData("Mascara", "cosmetics", 22000, "/images/cosmetics/Mascara.jpg"));
        list.add(new ProductSeedData("Setting Mist", "cosmetics", 35000, "/images/cosmetics/Setting Mist.jpg"));
        list.add(new ProductSeedData("Le Blush", "cosmetics", 25000, "/images/cosmetics/Le Blush.jpg"));
        list.add(new ProductSeedData("Fresh Wear Foundation", "cosmetics", 50000, "/images/cosmetics/Fresh Wear Foundation.jpg"));
        list.add(new ProductSeedData("Matte Lipstick", "cosmetics", 30000, "/images/cosmetics/Matte Lipstick.jpg"));

        // Category: electronic&accessories
        list.add(new ProductSeedData("Foldable Phone Holder", "electronic&accessories", 35000, "/images/electronic&accessories/Foldable Phone Holder.jpg"));
        list.add(new ProductSeedData("Wireless Earbuds", "electronic&accessories", 80000, "/images/electronic&accessories/Wireless Earbuds.jpg"));
        list.add(new ProductSeedData("USB Drive", "electronic&accessories", 25000, "/images/electronic&accessories/USB Drive.jpg"));
        list.add(new ProductSeedData("Wireless Mouse", "electronic&accessories", 15000, "/images/electronic&accessories/Wireless Mouse.jpg"));
        list.add(new ProductSeedData("3D Silicone Phone Cases", "electronic&accessories", 15000, "/images/electronic&accessories/3D Silicone Phone Cases.jpg"));
        list.add(new ProductSeedData("G-shape LED Light", "electronic&accessories", 35000, "/images/electronic&accessories/G-shape LED Light.jpg"));
        list.add(new ProductSeedData("Laptop Stand", "electronic&accessories", 25000, "/images/electronic&accessories/Laptop Stand.jpg"));
        list.add(new ProductSeedData("Stylus Pen", "electronic&accessories", 20000, "/images/electronic&accessories/Stylus Pen.jpg"));
        list.add(new ProductSeedData("Webcam", "electronic&accessories", 50000, "/images/electronic&accessories/Webcam.jpg"));
        list.add(new ProductSeedData("Bluetooth speaker with microphones", "electronic&accessories", 55000, "/images/electronic&accessories/Bluetooth speaker with microphones.jpg"));
        list.add(new ProductSeedData("LEG Ring Light", "electronic&accessories", 25000, "/images/electronic&accessories/LEG Ring Light.jpg"));

        return list;
    }
}
