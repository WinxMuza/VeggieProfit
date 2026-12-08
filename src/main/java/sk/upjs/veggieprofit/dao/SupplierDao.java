package sk.upjs.veggieprofit.dao;

import sk.upjs.veggieprofit.entity.Supplier;

import java.util.List;

public interface SupplierDao {
    List<Supplier> findAllByUserId(Long userId);
    Supplier findById(Long id);
    Supplier save(Supplier supplier);
    void update(Supplier supplier);
    void setActive(Long id, boolean active);
}