package com.supply.swift.service;

import com.supply.swift.model.Admin;
import com.supply.swift.model.Customer;
import com.supply.swift.model.Employee;
import com.supply.swift.repository.AdminRepository;
import com.supply.swift.repository.CustomerRepository;
import com.supply.swift.repository.EmployeeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private CustomerRepository customerRepository;

    private final org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder passwordEncoder = 
            new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();

    private boolean checkPasswordAndMigrate(String plainPassword, Object entity) {
        String storedPassword = null;
        if (entity instanceof Admin) {
            storedPassword = ((Admin) entity).getPassword();
        } else if (entity instanceof Employee) {
            storedPassword = ((Employee) entity).getPassword();
        } else if (entity instanceof Customer) {
            storedPassword = ((Customer) entity).getPassword();
        }
        
        if (storedPassword == null) {
            return false;
        }
        
        if (storedPassword.startsWith("$")) {
            try {
                return passwordEncoder.matches(plainPassword, storedPassword);
            } catch (Exception e) {
                return plainPassword.equals(storedPassword);
            }
        }
        
        // Legacy plain text check
        if (plainPassword.equals(storedPassword)) {
            // Migrate to hashed password
            String hashed = passwordEncoder.encode(plainPassword);
            if (entity instanceof Admin) {
                Admin a = (Admin) entity;
                a.setPassword(hashed);
                adminRepository.save(a);
            } else if (entity instanceof Employee) {
                Employee e = (Employee) entity;
                e.setPassword(hashed);
                employeeRepository.save(e);
            } else if (entity instanceof Customer) {
                Customer c = (Customer) entity;
                c.setPassword(hashed);
                customerRepository.save(c);
            }
            return true;
        }
        return false;
    }

    public Object login(String email, String password, String role) {
        if ("Admin".equalsIgnoreCase(role)) {
            Optional<Admin> admin = adminRepository.findByEmail(email);
            if (admin.isPresent() && checkPasswordAndMigrate(password, admin.get())) {
                return admin.get();
            }
        } else if ("Employee".equalsIgnoreCase(role)) {
            Optional<Employee> employee = employeeRepository.findByEmail(email);
            if (employee.isPresent() && checkPasswordAndMigrate(password, employee.get())) {
                return employee.get();
            }
        } else if ("Customer".equalsIgnoreCase(role)) {
            Optional<Customer> customer = customerRepository.findByEmail(email);
            if (customer.isPresent() && checkPasswordAndMigrate(password, customer.get())) {
                return customer.get();
            }
        }
        return null;
    }

    public Customer registerCustomer(String name, String phone, String address, String email, String password) {
        if (customerRepository.findByEmail(email).isPresent()) {
            return null; // Already exists
        }
        String hashedPassword = passwordEncoder.encode(password);
        Customer customer = new Customer(name, phone, address, email, hashedPassword);
        return customerRepository.save(customer);
    }
}
