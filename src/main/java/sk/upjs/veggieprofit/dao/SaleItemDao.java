package sk.upjs.veggieprofit.dao;

import sk.upjs.veggieprofit.entity.SaleItem;

import java.util.List;

public interface SaleItemDao {
    SaleItem save(SaleItem saleItem);
    List<SaleItem> findAllBySaleId(Long saleId);
}