package com.supply.swift.service;

import com.supply.swift.model.*;
import com.supply.swift.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ShipmentService {

    @Autowired
    private ShipmentRepository shipmentRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    public List<Shipment> getAllShipments() {
        return shipmentRepository.findAllByOrderByShipDateDesc();
    }

    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    public Employee saveEmployee(Employee employee) {
        return employeeRepository.save(employee);
    }

    public Optional<Employee> getEmployeeById(Integer id) {
        return employeeRepository.findById(id);
    }

    public void deleteEmployee(Integer id) {
        employeeRepository.deleteById(id);
    }

    @Transactional
    public Shipment createShipment(Integer orderId, Integer employeeId, LocalDate shipDate) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found"));

        Shipment shipment = new Shipment(shipDate, "In Transit", employee, order);
        shipment = shipmentRepository.save(shipment);

        // Update Order Status to Shipped
        order.setStatus("Shipped");
        orderRepository.save(order);

        return shipment;
    }

    @Transactional
    public void updateShipmentStatus(Integer shipmentId, String status) {
        Optional<Shipment> shipmentOpt = shipmentRepository.findById(shipmentId);
        if (shipmentOpt.isPresent()) {
            Shipment shipment = shipmentOpt.get();
            shipment.setStatus(status);
            shipmentRepository.save(shipment);

            // If shipment is delivered, update order status to Completed
            if ("Delivered".equalsIgnoreCase(status)) {
                Order order = shipment.getOrder();
                if (order != null) {
                    order.setStatus("Completed");
                    orderRepository.save(order);
                }
            } else if ("Cancelled".equalsIgnoreCase(status)) {
                Order order = shipment.getOrder();
                if (order != null) {
                    order.setStatus("Cancelled");
                    orderRepository.save(order);
                }
            }
        }
    }

    @Transactional
    public void deleteShipment(Integer shipmentId) {
        Optional<Shipment> shipmentOpt = shipmentRepository.findById(shipmentId);
        if (shipmentOpt.isPresent()) {
            Shipment shipment = shipmentOpt.get();
            Order order = shipment.getOrder();
            if (order != null) {
                order.setStatus("Processing");
                orderRepository.save(order);
            }
            shipmentRepository.delete(shipment);
        }
    }
}
