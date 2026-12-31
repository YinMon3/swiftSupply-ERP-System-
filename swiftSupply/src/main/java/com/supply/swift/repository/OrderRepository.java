package com.supply.swift.repository;

import com.supply.swift.model.Customer;
import com.supply.swift.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Integer> {
    List<Order> findByCustomerOrderByOrderDateDesc(Customer customer);
    List<Order> findByStatusOrderByOrderDateDesc(String status);
    List<Order> findAllByOrderByOrderDateDesc();
}
