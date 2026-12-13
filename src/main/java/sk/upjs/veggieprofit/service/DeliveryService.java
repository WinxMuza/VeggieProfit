package sk.upjs.veggieprofit.service;

import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.veggieprofit.dao.DeliveryDao;
import sk.upjs.veggieprofit.dao.DeliveryItemDao;
import sk.upjs.veggieprofit.dao.ProductDao;
import sk.upjs.veggieprofit.dao.SupplierDao;
import sk.upjs.veggieprofit.entity.Delivery;
import sk.upjs.veggieprofit.entity.DeliveryItem;
import sk.upjs.veggieprofit.entity.Product;
import sk.upjs.veggieprofit.entity.Supplier;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DeliveryService {

    private final DeliveryDao deliveryDao;
    private final DeliveryItemDao deliveryItemDao;
    private final ProductDao productDao;
    private final ProductService productService;
    private final SupplierDao supplierDao;
    private final TransactionTemplate transactionTemplate;

    public DeliveryService(DeliveryDao deliveryDao, DeliveryItemDao deliveryItemDao, ProductDao productDao, ProductService productService, SupplierDao supplierDao, TransactionTemplate transactionTemplate) {
        this.deliveryDao = deliveryDao;
        this.deliveryItemDao = deliveryItemDao;
        this.productDao = productDao;
        this.productService = productService;
        this.supplierDao = supplierDao;
        this.transactionTemplate = transactionTemplate;
    }

    //aktivne produkty, ktore sa daju objednat'
    public List<Product> getOrderableProducts(Long userId) {
        return productService.getProducts(userId).stream().filter(Product::active).toList();
    }

    //skontroluje dodavku a v jednej transakcii ulozi dodavku jej polozky a zmeni zasobu a priemernu cenu produktov
    public Delivery createDelivery(Long userId, Long supplierId, LocalDate date, List<DeliveryLine> lines) {
        if (date == null) {
            throw new IllegalArgumentException("Zadajte dátum dodávky!");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Dátum dodávky nemôže byť v budúcnosti!");
        }
        checkSupplier(userId, supplierId);
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("Pridajte aspoň jednu položku!");
        }

        Map<Long, Product> own = new HashMap<>();
        for (Product p : productService.getProducts(userId)) {
            own.put(p.id(), p);
        }

        Set<Long> seen = new HashSet<>();
        for (DeliveryLine line : lines) {
            if (line.quantity() == null || line.quantity().signum() <= 0) {
                throw new IllegalArgumentException("Množstvo musí byť väčšie ako 0!");
            }
            if (line.purchasePrice() == null || line.purchasePrice().signum() < 0) {
                throw new IllegalArgumentException("Nákupná cena nesmie byť záporná!");
            }
            Product p = own.get(line.product().id());
            if (p == null || !p.active()) {
                throw new IllegalArgumentException("Produkt „" + line.product().name() + "“ nie je možné objednať!");
            }
            if (!seen.add(p.id())) {
                throw new IllegalArgumentException("Produkt „" + p.name() + "“ je v dodávke viackrát!");
            }
        }

        return transactionTemplate.execute(status -> {
            Delivery delivery = deliveryDao.save(new Delivery(null, supplierId, date));
            for (DeliveryLine line : lines) {
                Product p = productDao.findById(line.product().id());

                deliveryItemDao.save(new DeliveryItem(null, delivery.id(), p.id(), line.quantity(), line.purchasePrice()));

                BigDecimal newStock = p.stock().add(line.quantity());
                BigDecimal newAvgCost = newAverageCost(p.stock(), p.avgCost(), line.quantity(), line.purchasePrice());
                productDao.updateStockAndAvgCost(p.id(), newStock, newAvgCost);
            }
            return delivery;
        });
    }

    //(stara zasoba x stara cena + nove mnozstvo x nova cena) / celkove mnozstvo
    static BigDecimal newAverageCost(BigDecimal stock, BigDecimal avgCost, BigDecimal quantity, BigDecimal purchasePrice) {
        BigDecimal oldValue = stock.multiply(avgCost);
        BigDecimal newValue = quantity.multiply(purchasePrice);
        return oldValue.add(newValue).divide(stock.add(quantity), 4, RoundingMode.HALF_UP);
    }

    //dodavatel' musi byt vybrany vlastny a aktivny
    private void checkSupplier(Long userId, Long supplierId) {
        Supplier supplier = supplierId == null ? null : supplierDao.findById(supplierId);
        if (supplier == null || !supplier.userId().equals(userId) || !supplier.active()) {
            throw new IllegalArgumentException("Vyberte dodávateľa!");
        }
    }
}