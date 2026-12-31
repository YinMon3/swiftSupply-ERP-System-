package com.supply.swift.repository;

import com.supply.swift.model.Product;
import com.supply.swift.model.Supplier;
import com.supply.swift.model.SupplierProduct;
import com.supply.swift.model.SupplierProductId;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SupplierProductRepository extends JpaRepository<SupplierProduct, SupplierProductId> {
    List<SupplierProduct> findByProduct(Product product);
    List<SupplierProduct> findBySupplier(Supplier supplier);
}
