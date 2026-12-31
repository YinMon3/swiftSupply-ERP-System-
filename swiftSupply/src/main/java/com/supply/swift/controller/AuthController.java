package com.supply.swift.controller;

import com.supply.swift.model.Customer;
import com.supply.swift.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    @Autowired
    private UserService userService;

    @GetMapping("/login")
    public String loginPage(@RequestParam(name = "role", defaultValue = "Customer") String role,
                            @RequestParam(name = "error", required = false) String error,
                            Model model) {
        model.addAttribute("role", role);
        if ("unauthorized".equals(error)) {
            model.addAttribute("errorMessage", "Access Denied. Please sign in first.");
        } else if ("invalid".equals(error)) {
            model.addAttribute("errorMessage", "Invalid email address or password.");
        }
        return "login";
    }

    @PostMapping("/login")
    public String loginProcess(@RequestParam("email") String email,
                               @RequestParam("password") String password,
                               @RequestParam("role") String role,
                               HttpSession session) {
        Object user = userService.login(email, password, role);
        if (user == null) {
            return "redirect:/login?role=" + role + "&error=invalid";
        }

        if ("Admin".equalsIgnoreCase(role)) {
            session.setAttribute("loggedInAdmin", user);
            return "redirect:/admin/dashboard";
        } else if ("Employee".equalsIgnoreCase(role)) {
            session.setAttribute("loggedInEmployee", user);
            return "redirect:/employee/dashboard";
        } else {
            session.setAttribute("loggedInCustomer", user);
            // If they had items in their cart, redirect back to cart
            if (session.getAttribute("cart") != null) {
                return "redirect:/cart";
            }
            return "redirect:/customer/dashboard";
        }
    }

    @GetMapping("/register")
    public String registerPage(@RequestParam(name = "error", required = false) String error, Model model) {
        if ("exists".equals(error)) {
            model.addAttribute("errorMessage", "This email address is already registered.");
        }
        return "register";
    }

    @PostMapping("/register")
    public String registerProcess(@RequestParam("name") String name,
                                  @RequestParam("phone") String phone,
                                  @RequestParam("address") String address,
                                  @RequestParam("email") String email,
                                  @RequestParam("password") String password,
                                  HttpSession session) {
        Customer customer = userService.registerCustomer(name, phone, address, email, password);
        if (customer == null) {
            return "redirect:/register?error=exists";
        }
        session.setAttribute("loggedInCustomer", customer);
        return "redirect:/customer/dashboard";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}
