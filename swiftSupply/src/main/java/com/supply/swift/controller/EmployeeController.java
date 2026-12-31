package com.supply.swift.controller;

import com.supply.swift.model.*;
import com.supply.swift.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/employee")
public class EmployeeController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ShipmentService shipmentService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private ProductService productService;

    @Autowired
    private com.supply.swift.repository.PurchaseOrderRepository purchaseOrderRepository;

    @Autowired
    private com.supply.swift.repository.SupplierRepository supplierRepository;

    @Autowired
    private com.supply.swift.repository.SupplierProductRepository supplierProductRepository;

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(name = "error", required = false) String error, Model model, jakarta.servlet.http.HttpSession session) {
        Employee currentEmployee = (Employee) session.getAttribute("loggedInEmployee");
        if (currentEmployee == null) {
            return "redirect:/login?role=Employee&error=unauthorized";
        }
        
        model.addAttribute("employeeRole", currentEmployee.getRole());
        model.addAttribute("orders", orderService.getAllOrders());
        model.addAttribute("inventories", inventoryService.getAllInventory());
        
        if ("Inventory Manager".equalsIgnoreCase(currentEmployee.getRole())) {
            model.addAttribute("warehouses", inventoryService.getAllWarehouses());
            model.addAttribute("products", productService.getAllProducts());
        }
        
        if ("stock_low".equals(error)) {
            model.addAttribute("errorMessage", "မှာယူထားသော ကုန်ပစ္စည်းအတွက် သိုလှောင်ရုံအတွင်း Stock မလုံလောက်ပါ။");
        }
        return "employee/dashboard";
    }

    @PostMapping("/orders/confirm/{id}")
    public String confirmOrder(@PathVariable("id") Integer orderId, 
                               @RequestParam("warehouseId") Integer warehouseId,
                               jakarta.servlet.http.HttpSession session) {
        Employee currentEmployee = (Employee) session.getAttribute("loggedInEmployee");
        if (currentEmployee == null || !"Inventory Manager".equalsIgnoreCase(currentEmployee.getRole())) {
            return "redirect:/login?role=Employee&error=unauthorized";
        }
        
        boolean success = orderService.confirmOrder(orderId, warehouseId);
        if (!success) {
            return "redirect:/employee/dashboard?error=stock_low";
        }
        return "redirect:/employee/dashboard?success=confirmed";
    }

    @PostMapping("/orders/cancel/{id}")
    public String cancelOrder(@PathVariable("id") Integer orderId, jakarta.servlet.http.HttpSession session) {
        Employee currentEmployee = (Employee) session.getAttribute("loggedInEmployee");
        if (currentEmployee == null || !"Inventory Manager".equalsIgnoreCase(currentEmployee.getRole())) {
            return "redirect:/login?role=Employee&error=unauthorized";
        }
        
        orderService.updateOrderStatus(orderId, "Cancelled");
        return "redirect:/employee/dashboard?success=cancelled";
    }

    @PostMapping("/inventory/transfer")
    public String transferStock(@RequestParam("fromWarehouseId") Integer fromWarehouseId,
                                @RequestParam("toWarehouseId") Integer toWarehouseId,
                                @RequestParam("productId") Integer productId,
                                @RequestParam("quantity") Integer quantity,
                                jakarta.servlet.http.HttpSession session) {
        Employee currentEmployee = (Employee) session.getAttribute("loggedInEmployee");
        if (currentEmployee == null || !"Inventory Manager".equalsIgnoreCase(currentEmployee.getRole())) {
            return "redirect:/login?role=Employee&error=unauthorized";
        }
        
        boolean success = inventoryService.transferStock(fromWarehouseId, toWarehouseId, productId, quantity);
        if (!success) {
            return "redirect:/employee/dashboard?error=transfer_failed";
        }
        return "redirect:/employee/dashboard?success=transferred";
    }

    @GetMapping("/shipments")
    public String shipments(Model model, jakarta.servlet.http.HttpSession session) {
        Employee currentEmployee = (Employee) session.getAttribute("loggedInEmployee");
        if (currentEmployee == null) {
            return "redirect:/login?role=Employee&error=unauthorized";
        }

        List<Shipment> shipments;
        if ("Delivery Dispatcher".equalsIgnoreCase(currentEmployee.getRole())) {
            shipments = shipmentService.getAllShipments().stream()
                    .filter(s -> s.getEmployee() != null && s.getEmployee().getEmployeeId().equals(currentEmployee.getEmployeeId()))
                    .toList();
        } else {
            shipments = shipmentService.getAllShipments();
        }

        model.addAttribute("shipments", shipments);
        model.addAttribute("employees", shipmentService.getAllEmployees());
        model.addAttribute("employeeRole", currentEmployee.getRole());
        
        // Orders ready for shipment (status = Processing)
        List<Order> processingOrders = orderService.getAllOrders().stream()
                .filter(o -> "Processing".equalsIgnoreCase(o.getStatus()))
                .toList();
        model.addAttribute("orders", processingOrders);

        return "employee/shipments";
    }

    @PostMapping("/shipments/create")
    public String createShipment(@RequestParam("orderId") Integer orderId,
                                 @RequestParam("employeeId") Integer employeeId,
                                 @RequestParam("shipDate") String shipDate,
                                 jakarta.servlet.http.HttpSession session) {
        Employee currentEmployee = (Employee) session.getAttribute("loggedInEmployee");
        if (currentEmployee == null || !"Inventory Manager".equalsIgnoreCase(currentEmployee.getRole())) {
            return "redirect:/login?role=Employee&error=unauthorized";
        }
        
        try {
            shipmentService.createShipment(orderId, employeeId, LocalDate.parse(shipDate));
        } catch (Exception e) {
            return "redirect:/employee/shipments?error=failed";
        }
        return "redirect:/employee/shipments?success=created";
    }

    @PostMapping("/shipments/update-status")
    public String updateShipmentStatus(@RequestParam("shipmentId") Integer shipmentId,
                                         @RequestParam("status") String status,
                                         jakarta.servlet.http.HttpSession session) {
        Employee currentEmployee = (Employee) session.getAttribute("loggedInEmployee");
        if (currentEmployee == null) {
            return "redirect:/login?role=Employee&error=unauthorized";
        }
        
        java.util.Optional<Shipment> shipmentOpt = shipmentService.getAllShipments().stream()
                .filter(s -> s.getShipmentId().equals(shipmentId))
                .findFirst();
        
        if (shipmentOpt.isPresent()) {
            Shipment s = shipmentOpt.get();
            boolean isAssignedCourier = s.getEmployee() != null && s.getEmployee().getEmployeeId().equals(currentEmployee.getEmployeeId());
            boolean isLogistics = "Inventory Manager".equalsIgnoreCase(currentEmployee.getRole());
            
            if (isAssignedCourier || isLogistics) {
                shipmentService.updateShipmentStatus(shipmentId, status);
                return "redirect:/employee/shipments?success=updated";
            }
        }
        return "redirect:/employee/shipments?error=unauthorized";
    }

    @GetMapping("/purchases")
    public String purchases(Model model, jakarta.servlet.http.HttpSession session) {
        Employee currentEmployee = (Employee) session.getAttribute("loggedInEmployee");
        if (currentEmployee == null || !"Inventory Manager".equalsIgnoreCase(currentEmployee.getRole())) {
            return "redirect:/login?role=Employee&error=unauthorized";
        }
        model.addAttribute("employeeRole", currentEmployee.getRole());
        model.addAttribute("purchaseOrders", purchaseOrderRepository.findAll());
        model.addAttribute("suppliers", supplierRepository.findAll());
        model.addAttribute("products", productService.getAllProducts());
        model.addAttribute("warehouses", inventoryService.getAllWarehouses());
        model.addAttribute("supplierProducts", supplierProductRepository.findAll());
        return "employee/purchases";
    }

    @PostMapping("/purchases/create")
    public String createPurchaseOrder(@RequestParam("supplierId") Integer supplierId,
                                      @RequestParam("productId") Integer productId,
                                      @RequestParam("warehouseId") Integer warehouseId,
                                      @RequestParam("quantity") Integer quantity,
                                      jakarta.servlet.http.HttpSession session) {
        Employee currentEmployee = (Employee) session.getAttribute("loggedInEmployee");
        if (currentEmployee == null || !"Inventory Manager".equalsIgnoreCase(currentEmployee.getRole())) {
            return "redirect:/login?role=Employee&error=unauthorized";
        }

        Supplier supplier = supplierRepository.findById(supplierId).orElseThrow();
        Product product = productService.getProductById(productId).orElseThrow();
        Warehouse warehouse = inventoryService.getWarehouseById(warehouseId).orElseThrow();

        // Find price mapping if it exists
        java.math.BigDecimal purchasePrice = supplierProductRepository.findAll().stream()
                .filter(sp -> sp.getSupplier().getSupplierId().equals(supplierId) && sp.getProduct().getProductId().equals(productId))
                .map(sp -> sp.getSupplyPrice())
                .findFirst().orElse(product.getUnitPrice().multiply(new java.math.BigDecimal("0.7"))); // default 30% discount if no mapping exists

        PurchaseOrder po = new PurchaseOrder(supplier, product, warehouse, quantity, purchasePrice, LocalDate.now(), "Ordered");
        purchaseOrderRepository.save(po);

        return "redirect:/employee/purchases?success=po_created";
    }

    @PostMapping("/purchases/receive/{id}")
    public String receivePurchaseOrder(@PathVariable("id") Integer poId, jakarta.servlet.http.HttpSession session) {
        Employee currentEmployee = (Employee) session.getAttribute("loggedInEmployee");
        if (currentEmployee == null || !"Inventory Manager".equalsIgnoreCase(currentEmployee.getRole())) {
            return "redirect:/login?role=Employee&error=unauthorized";
        }

        java.util.Optional<PurchaseOrder> poOpt = purchaseOrderRepository.findById(poId);
        if (poOpt.isPresent()) {
            PurchaseOrder po = poOpt.get();
            if ("Ordered".equalsIgnoreCase(po.getStatus())) {
                // Add stock to warehouse
                inventoryService.restockWarehouse(po.getProduct(), po.getWarehouse().getWarehouseId(), po.getQuantity());
                po.setStatus("Received");
                purchaseOrderRepository.save(po);
            }
        }

        return "redirect:/employee/purchases?success=po_received";
    }

    @PostMapping("/shipments/delete/{id}")
    public String deleteShipment(@PathVariable("id") Integer id, jakarta.servlet.http.HttpSession session) {
        Employee currentEmployee = (Employee) session.getAttribute("loggedInEmployee");
        if (currentEmployee == null || !"Inventory Manager".equalsIgnoreCase(currentEmployee.getRole())) {
            return "redirect:/login?role=Employee&error=unauthorized";
        }
        shipmentService.deleteShipment(id);
        return "redirect:/employee/shipments?success=deleted";
    }
}
