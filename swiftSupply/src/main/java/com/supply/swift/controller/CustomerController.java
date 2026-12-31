package com.supply.swift.controller;

import com.supply.swift.model.*;
import com.supply.swift.service.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/customer")
public class CustomerController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ProductService productService;

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        Customer customer = (Customer) session.getAttribute("loggedInCustomer");
        if (customer == null) {
            return "redirect:/login?role=Customer";
        }

        List<Order> orders = orderService.getOrdersByCustomer(customer);
        model.addAttribute("orders", orders);
        model.addAttribute("customerName", customer.getName());
        return "customer/dashboard";
    }

    @GetMapping("/orders/{id}")
    public String orderDetails(@PathVariable("id") Integer orderId, HttpSession session, Model model) {
        Customer customer = (Customer) session.getAttribute("loggedInCustomer");
        if (customer == null) {
            return "redirect:/login?role=Customer";
        }

        Order order = orderService.getOrderById(orderId).orElse(null);
        if (order == null || !order.getCustomer().getCustomerId().equals(customer.getCustomerId())) {
            return "redirect:/customer/dashboard";
        }

        List<OrderDetail> details = orderService.getOrderDetails(order);
        model.addAttribute("order", order);
        model.addAttribute("orderDetails", details);
        
        return "customer/order_details";
    }
}
