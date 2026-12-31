package com.supply.swift.service;

import com.supply.swift.model.*;
import com.supply.swift.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderDetailRepository orderDetailRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private InventoryService inventoryService;

    @Transactional
    public Order placeOrder(Customer customer, Map<Integer, Integer> cartItems) {
        if (cartItems == null || cartItems.isEmpty()) {
            throw new IllegalArgumentException("Cart is empty");
        }

        // Create Order
        Order order = new Order(LocalDate.now(), "Pending", customer);
        order = orderRepository.save(order);

        // Create Order Details
        for (Map.Entry<Integer, Integer> entry : cartItems.entrySet()) {
            Product product = productRepository.findById(entry.getKey())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found: " + entry.getKey()));
            
            OrderDetail detail = new OrderDetail(order, product, entry.getValue());
            orderDetailRepository.save(detail);
        }

        return order;
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAllByOrderByOrderDateDesc();
    }

    public List<Order> getOrdersByCustomer(Customer customer) {
        return orderRepository.findByCustomerOrderByOrderDateDesc(customer);
    }

    public Optional<Order> getOrderById(Integer id) {
        return orderRepository.findById(id);
    }

    public List<OrderDetail> getOrderDetails(Order order) {
        return orderDetailRepository.findByOrder(order);
    }

    @Transactional
    public synchronized boolean confirmOrder(Integer orderId, Integer warehouseId) {
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (orderOpt.isEmpty()) {
            return false;
        }

        Order order = orderOpt.get();
        if (!"Pending".equalsIgnoreCase(order.getStatus())) {
            return false; // Order must be in Pending status to confirm
        }

        List<OrderDetail> details = orderDetailRepository.findByOrder(order);

        // Check if stock is available for all products specifically in this warehouse
        for (OrderDetail detail : details) {
            if (!inventoryService.checkWarehouseStock(detail.getProduct(), warehouseId, detail.getQuantity())) {
                return false; // Insufficient stock in selected warehouse
            }
        }

        // Deduct stock for all products specifically from this warehouse
        for (OrderDetail detail : details) {
            inventoryService.deductWarehouseStock(detail.getProduct(), warehouseId, detail.getQuantity());
        }

        // Update status
        order.setStatus("Processing");
        orderRepository.save(order);

        return true;
    }

    public void updateOrderStatus(Integer orderId, String status) {
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (orderOpt.isPresent()) {
            Order order = orderOpt.get();
            order.setStatus(status);
            orderRepository.save(order);
        }
    }
}
