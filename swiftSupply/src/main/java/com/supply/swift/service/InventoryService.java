package com.supply.swift.service;

import com.supply.swift.model.Inventory;
import com.supply.swift.model.Product;
import com.supply.swift.model.Warehouse;
import com.supply.swift.repository.InventoryRepository;
import com.supply.swift.repository.WarehouseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class InventoryService {

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private WarehouseRepository warehouseRepository;

    public List<Inventory> getAllInventory() {
        return inventoryRepository.findAll();
    }

    public List<Inventory> getLowStockInventory() {
        return inventoryRepository.findLowStockItems();
    }

    public List<Warehouse> getAllWarehouses() {
        return warehouseRepository.findAll();
    }

    public Warehouse saveWarehouse(Warehouse warehouse) {
        return warehouseRepository.save(warehouse);
    }

    public Optional<Warehouse> getWarehouseById(Integer id) {
        return warehouseRepository.findById(id);
    }

    public boolean checkStock(Product product, Integer quantityRequired) {
        List<Inventory> inventoryList = inventoryRepository.findByProduct(product);
        int totalAvailable = inventoryList.stream().mapToInt(Inventory::getQuantity).sum();
        return totalAvailable >= quantityRequired;
    }

    public synchronized boolean deductStock(Product product, Integer quantityToDeduct) {
        List<Inventory> inventoryList = inventoryRepository.findByProduct(product);
        int remaining = quantityToDeduct;
        
        // Try to deduct from warehouses sequentially
        for (Inventory inv : inventoryList) {
            if (inv.getQuantity() >= remaining) {
                inv.setQuantity(inv.getQuantity() - remaining);
                inventoryRepository.save(inv);
                remaining = 0;
                break;
            } else {
                remaining -= inv.getQuantity();
                inv.setQuantity(0);
                inventoryRepository.save(inv);
            }
        }
        return remaining == 0;
    }

    public synchronized boolean transferStock(Integer fromWarehouseId, Integer toWarehouseId, Integer productId, Integer quantity) {
        Optional<Warehouse> fromWhOpt = warehouseRepository.findById(fromWarehouseId);
        Optional<Warehouse> toWhOpt = warehouseRepository.findById(toWarehouseId);
        if (fromWhOpt.isEmpty() || toWhOpt.isEmpty() || quantity <= 0) {
            return false;
        }

        Warehouse fromWh = fromWhOpt.get();
        Warehouse toWh = toWhOpt.get();

        // Find inventory record in from warehouse
        List<Inventory> fromInvs = inventoryRepository.findByWarehouse(fromWh);
        Inventory fromInv = fromInvs.stream()
                .filter(i -> i.getProduct().getProductId().equals(productId))
                .findFirst().orElse(null);

        if (fromInv == null || fromInv.getQuantity() < quantity) {
            return false; // Not enough stock to transfer
        }

        // Find or create inventory record in to warehouse
        List<Inventory> toInvs = inventoryRepository.findByWarehouse(toWh);
        Inventory toInv = toInvs.stream()
                .filter(i -> i.getProduct().getProductId().equals(productId))
                .findFirst().orElse(null);

        if (toInv == null) {
            toInv = new Inventory(fromInv.getProduct(), toWh, 0, 10);
        }

        fromInv.setQuantity(fromInv.getQuantity() - quantity);
        toInv.setQuantity(toInv.getQuantity() + quantity);

        inventoryRepository.save(fromInv);
        inventoryRepository.save(toInv);
        return true;
    }

    public void deleteWarehouse(Integer id) {
        warehouseRepository.deleteById(id);
    }

    public boolean checkWarehouseStock(Product product, Integer warehouseId, Integer quantityRequired) {
        Optional<Warehouse> whOpt = warehouseRepository.findById(warehouseId);
        if (whOpt.isEmpty()) {
            return false;
        }
        List<Inventory> inventoryList = inventoryRepository.findByWarehouse(whOpt.get());
        Inventory inv = inventoryList.stream()
                .filter(i -> i.getProduct().getProductId().equals(product.getProductId()))
                .findFirst().orElse(null);
        return inv != null && inv.getQuantity() >= quantityRequired;
    }

    public synchronized boolean deductWarehouseStock(Product product, Integer warehouseId, Integer quantityToDeduct) {
        Optional<Warehouse> whOpt = warehouseRepository.findById(warehouseId);
        if (whOpt.isEmpty()) {
            return false;
        }
        List<Inventory> inventoryList = inventoryRepository.findByWarehouse(whOpt.get());
        Inventory inv = inventoryList.stream()
                .filter(i -> i.getProduct().getProductId().equals(product.getProductId()))
                .findFirst().orElse(null);
        if (inv != null && inv.getQuantity() >= quantityToDeduct) {
            inv.setQuantity(inv.getQuantity() - quantityToDeduct);
            inventoryRepository.save(inv);
            return true;
        }
        return false;
    }

    public synchronized void restockWarehouse(Product product, Integer warehouseId, Integer quantityToAdd) {
        Optional<Warehouse> whOpt = warehouseRepository.findById(warehouseId);
        if (whOpt.isEmpty()) {
            return;
        }
        Warehouse wh = whOpt.get();
        List<Inventory> inventoryList = inventoryRepository.findByWarehouse(wh);
        Inventory inv = inventoryList.stream()
                .filter(i -> i.getProduct().getProductId().equals(product.getProductId()))
                .findFirst().orElse(null);
        if (inv == null) {
            inv = new Inventory(product, wh, quantityToAdd, 10);
        } else {
            inv.setQuantity(inv.getQuantity() + quantityToAdd);
        }
        inventoryRepository.save(inv);
    }
}
