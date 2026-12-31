package com.supply.swift.controller;

import com.supply.swift.model.Customer;
import com.supply.swift.model.Product;
import com.supply.swift.service.OrderService;
import com.supply.swift.service.ProductService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Controller
public class CartController {

    @Autowired
    private ProductService productService;

    @Autowired
    private OrderService orderService;

    @GetMapping("/cart")
    public String viewCart(HttpSession session, Model model) {
        Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
        if (cart == null) {
            cart = new HashMap<>();
        }

        Map<Product, Integer> cartDetails = new HashMap<>();
        BigDecimal grandTotal = BigDecimal.ZERO;

        for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
            Product product = productService.getProductById(entry.getKey()).orElse(null);
            if (product != null) {
                cartDetails.put(product, entry.getValue());
                BigDecimal itemCost = product.getUnitPrice().multiply(BigDecimal.valueOf(entry.getValue()));
                grandTotal = grandTotal.add(itemCost);
            }
        }

        model.addAttribute("cartItems", cartDetails);
        model.addAttribute("grandTotal", grandTotal);
        return "cart";
    }

    @PostMapping("/cart/add")
    public Object addToCart(@RequestParam("productId") Integer productId,
                            @RequestParam(name = "quantity", defaultValue = "1") Integer quantity,
                            @RequestHeader(value = "referer", required = false) String referer,
                            @RequestHeader(value = "X-Requested-With", required = false) String requestedWith,
                            HttpSession session) {
        Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
        if (cart == null) {
            cart = new HashMap<>();
            session.setAttribute("cart", cart);
        }

        cart.put(productId, cart.getOrDefault(productId, 0) + quantity);
        
        int cartSize = cart.values().stream().mapToInt(Integer::intValue).sum();
        
        if ("XMLHttpRequest".equals(requestedWith)) {
            Map<String, Object> responseBody = new HashMap<>();
            responseBody.put("success", true);
            responseBody.put("cartSize", cartSize);
            return new ResponseEntity<>(responseBody, HttpStatus.OK);
        }
        
        if (referer != null && !referer.isEmpty()) {
            return "redirect:" + referer;
        }
        return "redirect:/";
    }

    @PostMapping("/cart/update")
    public String updateCart(@RequestParam("productId") Integer productId,
                               @RequestParam("quantity") Integer quantity,
                               HttpSession session) {
        Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
        if (cart != null && cart.containsKey(productId)) {
            if (quantity <= 0) {
                cart.remove(productId);
            } else {
                cart.put(productId, quantity);
            }
        }
        return "redirect:/cart";
    }

    @PostMapping("/cart/remove")
    public String removeFromCart(@RequestParam("productId") Integer productId, HttpSession session) {
        Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
        if (cart != null && cart.containsKey(productId)) {
            int currentQty = cart.get(productId);
            if (currentQty > 1) {
                cart.put(productId, currentQty - 1);
            } else {
                cart.remove(productId);
            }
        }
        return "redirect:/cart";
    }

    @PostMapping("/cart/checkout")
    public String checkout(HttpSession session) {
        Customer customer = (Customer) session.getAttribute("loggedInCustomer");
        if (customer == null) {
            return "redirect:/login?role=Customer&error=unauthorized";
        }

        Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
        if (cart == null || cart.isEmpty()) {
            return "redirect:/cart";
        }

        orderService.placeOrder(customer, cart);
        session.removeAttribute("cart"); // Clear cart
        
        return "redirect:/customer/dashboard?success=ordered";
    }
}
