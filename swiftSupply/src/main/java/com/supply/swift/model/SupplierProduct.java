package com.supply.swift.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "SUPPLIER_PRODUCT")
public class SupplierProduct {

    @EmbeddedId
    private SupplierProductId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("supplierId")
    @JoinColumn(name = "SupplierID")
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("productId")
    @JoinColumn(name = "ProductID")
    private Product product;

    @Column(name = "SupplyPrice", nullable = false, precision = 10, scale = 2)
    private BigDecimal supplyPrice;

    @Column(name = "LeadTime", nullable = false)
    private String leadTime;

    public SupplierProduct() {}

    public SupplierProduct(Supplier supplier, Product product, BigDecimal supplyPrice, String leadTime) {
        this.supplier = supplier;
        this.product = product;
        this.supplyPrice = supplyPrice;
        this.leadTime = leadTime;
        this.id = new SupplierProductId(supplier.getSupplierId(), product.getProductId());
    }

    public SupplierProductId getId() {
        return id;
    }

    public void setId(SupplierProductId id) {
        this.id = id;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public void setSupplier(Supplier supplier) {
        this.supplier = supplier;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public BigDecimal getSupplyPrice() {
        return supplyPrice;
    }

    public void setSupplyPrice(BigDecimal supplyPrice) {
        this.supplyPrice = supplyPrice;
    }

    public String getLeadTime() {
        return leadTime;
    }

    public void setLeadTime(String leadTime) {
        this.leadTime = leadTime;
    }
}
