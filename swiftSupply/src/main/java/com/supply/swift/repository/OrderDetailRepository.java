package com.supply.swift.repository;

import com.supply.swift.model.Order;
import com.supply.swift.model.OrderDetail;
import com.supply.swift.model.OrderDetailId;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderDetailRepository extends JpaRepository<OrderDetail, OrderDetailId> {
    List<OrderDetail> findByOrder(Order order);
}
