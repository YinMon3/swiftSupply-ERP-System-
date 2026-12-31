package com.supply.swift.controller;

import com.supply.swift.model.*;
import com.supply.swift.service.*;
import com.supply.swift.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ShipmentService shipmentService;

    private final org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder passwordEncoder = 
            new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private ProductService productService;

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private SupplierProductRepository supplierProductRepository;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        // Metrics
        long totalOrders = orderService.getAllOrders().size();
        long totalShipments = shipmentService.getAllShipments().size();
        long lowStockCount = inventoryService.getLowStockInventory().size();
        long totalSuppliers = supplierRepository.count();

        model.addAttribute("totalOrders", totalOrders);
        model.addAttribute("totalShipments", totalShipments);
        model.addAttribute("lowStockCount", lowStockCount);
        model.addAttribute("totalSuppliers", totalSuppliers);

        // Recent Orders
        List<Order> recentOrders = orderService.getAllOrders();
        if (recentOrders.size() > 5) {
            recentOrders = recentOrders.subList(0, 5);
        }
        model.addAttribute("recentOrders", recentOrders);

        // Low stock items
        model.addAttribute("lowStockInvs", inventoryService.getLowStockInventory());

        return "admin/dashboard";
    }

    @GetMapping("/employees")
    public String employees(Model model) {
        model.addAttribute("employees", shipmentService.getAllEmployees());
        return "admin/employees";
    }

    @PostMapping("/employees/add")
    public String addEmployee(@RequestParam("name") String name,
                              @RequestParam("role") String role,
                              @RequestParam("phone") String phone,
                              @RequestParam("email") String email,
                              @RequestParam("password") String password) {
        shipmentService.saveEmployee(new Employee(name, role, phone, email, passwordEncoder.encode(password)));
        return "redirect:/admin/employees";
    }

    @PostMapping("/employees/delete/{id}")
    public String deleteEmployee(@PathVariable("id") Integer id) {
        shipmentService.deleteEmployee(id);
        return "redirect:/admin/employees";
    }

    @PostMapping("/employees/update")
    public String updateEmployee(@RequestParam("employeeId") Integer employeeId,
                                 @RequestParam("name") String name,
                                 @RequestParam("role") String role,
                                 @RequestParam("phone") String phone,
                                 @RequestParam("email") String email,
                                 @RequestParam(value = "password", required = false) String password) {
        Optional<Employee> empOpt = shipmentService.getEmployeeById(employeeId);
        if (empOpt.isPresent()) {
            Employee emp = empOpt.get();
            emp.setName(name);
            emp.setRole(role);
            emp.setPhone(phone);
            emp.setEmail(email);
            if (password != null && !password.trim().isEmpty()) {
                emp.setPassword(passwordEncoder.encode(password));
            }
            shipmentService.saveEmployee(emp);
        }
        return "redirect:/admin/employees";
    }

    @GetMapping("/warehouses")
    public String warehouses(Model model) {
        model.addAttribute("warehouses", inventoryService.getAllWarehouses());
        return "admin/warehouses";
    }

    @PostMapping("/warehouses/add")
    public String addWarehouse(@RequestParam("name") String name,
                                @RequestParam("location") String location,
                                @RequestParam("capacity") Integer capacity) {
        inventoryService.saveWarehouse(new Warehouse(name, location, capacity));
        return "redirect:/admin/warehouses";
    }

    @PostMapping("/warehouses/delete/{id}")
    public String deleteWarehouse(@PathVariable("id") Integer id) {
        inventoryService.deleteWarehouse(id);
        return "redirect:/admin/warehouses";
    }

    @PostMapping("/warehouses/update")
    public String updateWarehouse(@RequestParam("warehouseId") Integer warehouseId,
                                  @RequestParam("name") String name,
                                  @RequestParam("location") String location,
                                  @RequestParam("capacity") Integer capacity) {
        Optional<Warehouse> whOpt = inventoryService.getWarehouseById(warehouseId);
        if (whOpt.isPresent()) {
            Warehouse wh = whOpt.get();
            wh.setWarehouseName(name);
            wh.setLocation(location);
            wh.setCapacity(capacity);
            inventoryService.saveWarehouse(wh);
        }
        return "redirect:/admin/warehouses";
    }

    @GetMapping("/suppliers")
    public String suppliers(Model model) {
        model.addAttribute("suppliers", supplierRepository.findAll());
        model.addAttribute("supplierProducts", supplierProductRepository.findAll());
        model.addAttribute("products", productService.getAllProducts());
        return "admin/suppliers";
    }

    @PostMapping("/suppliers/add")
    public String addSupplier(@RequestParam("name") String name,
                              @RequestParam("contact") String contact,
                              @RequestParam("phone") String phone,
                              @RequestParam("email") String email,
                              @RequestParam("address") String address) {
        supplierRepository.save(new Supplier(name, contact, phone, email, address));
        return "redirect:/admin/suppliers";
    }

    @PostMapping("/suppliers/delete/{id}")
    public String deleteSupplier(@PathVariable("id") Integer id) {
        supplierRepository.deleteById(id);
        return "redirect:/admin/suppliers";
    }

    @PostMapping("/suppliers/update")
    public String updateSupplier(@RequestParam("supplierId") Integer supplierId,
                                 @RequestParam("name") String name,
                                 @RequestParam("contact") String contact,
                                 @RequestParam("phone") String phone,
                                 @RequestParam("email") String email,
                                 @RequestParam("address") String address) {
        Optional<Supplier> supOpt = supplierRepository.findById(supplierId);
        if (supOpt.isPresent()) {
            Supplier sup = supOpt.get();
            sup.setSupplierName(name);
            sup.setContactName(contact);
            sup.setPhone(phone);
            sup.setEmail(email);
            sup.setAddress(address);
            supplierRepository.save(sup);
        }
        return "redirect:/admin/suppliers";
    }

    @PostMapping("/suppliers/map")
    public String mapSupplierProduct(@RequestParam("supplierId") Integer supplierId,
                                     @RequestParam("productId") Integer productId,
                                     @RequestParam("supplyPrice") BigDecimal supplyPrice,
                                     @RequestParam("leadTime") String leadTime) {
        Supplier supplier = supplierRepository.findById(supplierId).orElse(null);
        Product product = productService.getProductById(productId).orElse(null);
        if (supplier != null && product != null) {
            supplierProductRepository.save(new SupplierProduct(supplier, product, supplyPrice, leadTime));
        }
        return "redirect:/admin/suppliers";
    }

    @GetMapping("/inventory")
    public String inventory(Model model) {
        model.addAttribute("inventories", inventoryService.getAllInventory());
        model.addAttribute("warehouses", inventoryService.getAllWarehouses());
        model.addAttribute("products", productService.getAllProducts());
        return "admin/inventory";
    }

    @PostMapping("/inventory/transfer")
    public String transferStock(@RequestParam("fromWarehouseId") Integer fromWarehouseId,
                                @RequestParam("toWarehouseId") Integer toWarehouseId,
                                @RequestParam("productId") Integer productId,
                                @RequestParam("quantity") Integer quantity,
                                Model model) {
        boolean success = inventoryService.transferStock(fromWarehouseId, toWarehouseId, productId, quantity);
        if (!success) {
            return "redirect:/admin/inventory?error=transfer_failed";
        }
        return "redirect:/admin/inventory?success=transferred";
    }

    @GetMapping("/products")
    public String products(Model model) {
        model.addAttribute("products", productService.getAllProducts());
        return "admin/products";
    }

    @PostMapping("/products/add")
    public String addProduct(@RequestParam("name") String name,
                             @RequestParam("category") String category,
                             @RequestParam("price") BigDecimal price,
                             @RequestParam("description") String description,
                             @RequestParam("imagePath") String imagePath) {
        Product product = new Product(name, category, price, description, imagePath);
        productService.saveProduct(product);
        return "redirect:/admin/products";
    }

    @PostMapping("/products/delete/{id}")
    public String deleteProduct(@PathVariable("id") Integer id) {
        productService.deleteProduct(id);
        return "redirect:/admin/products";
    }

    @PostMapping("/products/update")
    public String updateProduct(@RequestParam("productId") Integer productId,
                                @RequestParam("name") String name,
                                @RequestParam("category") String category,
                                @RequestParam("price") BigDecimal price,
                                @RequestParam("description") String description,
                                @RequestParam("imagePath") String imagePath) {
        Optional<Product> prodOpt = productService.getProductById(productId);
        if (prodOpt.isPresent()) {
            Product product = prodOpt.get();
            product.setProductName(name);
            product.setCategory(category);
            product.setUnitPrice(price);
            product.setDescription(description);
            product.setImagePath(imagePath);
            productService.saveProduct(product);
        }
        return "redirect:/admin/products";
    }
}

