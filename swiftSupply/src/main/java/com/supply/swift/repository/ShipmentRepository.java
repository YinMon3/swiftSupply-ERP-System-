package com.supply.swift.repository;

import com.supply.swift.model.Order;
import com.supply.swift.model.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ShipmentRepository extends JpaRepository<Shipment, Integer> {
    List<Shipment> findByOrder(Order order);
    List<Shipment> findAllByOrderByShipDateDesc();
}
