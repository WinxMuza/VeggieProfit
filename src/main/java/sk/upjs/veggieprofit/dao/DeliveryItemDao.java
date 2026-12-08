package sk.upjs.veggieprofit.dao;

import sk.upjs.veggieprofit.entity.DeliveryItem;

import java.util.List;

public interface DeliveryItemDao {

    DeliveryItem save(DeliveryItem item);
    List<DeliveryItem> findAllByDeliveryId(Long deliveryId);
}