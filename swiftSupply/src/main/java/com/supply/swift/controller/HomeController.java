package com.supply.swift.controller;

import com.supply.swift.model.Product;
import com.supply.swift.service.ProductService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class HomeController {

    @Autowired
    private ProductService productService;

    @GetMapping({"/", "/home"})
    public String home(@RequestParam(name = "category", required = false) String category,
                       @RequestParam(name = "search", required = false) String search,
                       Model model, HttpSession session) {
        
        List<Product> products;
        if (search != null && !search.trim().isEmpty()) {
            products = productService.searchProducts(search.trim());
            model.addAttribute("searchQuery", search);
        } else if (category != null && !category.trim().isEmpty()) {
            products = productService.getProductsByCategory(category.trim());
            model.addAttribute("selectedCategory", category);
        } else {
            products = productService.getAllProducts();
        }

        // Get Cart count
        Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
        int cartSize = (cart != null) ? cart.values().stream().mapToInt(Integer::intValue).sum() : 0;

        model.addAttribute("products", products);
        model.addAttribute("cartSize", cartSize);
        model.addAttribute("categories", List.of("bag", "cosmetics", "electronic&accessories"));
        
        return "home";
    }

    @GetMapping("/product/{id}")
    public String productDetail(@PathVariable("id") Integer id, Model model, HttpSession session) {
        Product product = productService.getProductById(id).orElse(null);
        if (product == null) {
            return "redirect:/";
        }
        
        Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
        int cartSize = (cart != null) ? cart.values().stream().mapToInt(Integer::intValue).sum() : 0;
        
        model.addAttribute("product", product);
        model.addAttribute("cartSize", cartSize);
        return "product_detail";
    }
}

