package sk.upjs.veggieprofit.service;

import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.veggieprofit.dao.ProductDao;
import sk.upjs.veggieprofit.dao.SaleDao;
import sk.upjs.veggieprofit.dao.SaleItemDao;
import sk.upjs.veggieprofit.entity.Product;
import sk.upjs.veggieprofit.entity.Sale;
import sk.upjs.veggieprofit.entity.SaleItem;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SaleService {

    private final SaleDao saleDao;
    private final SaleItemDao saleItemDao;
    private final ProductDao productDao;
    private final ProductService productService;
    private final TransactionTemplate transactionTemplate;

    public SaleService(SaleDao saleDao, SaleItemDao saleItemDao,
                       ProductDao productDao, ProductService productService,
                       TransactionTemplate transactionTemplate) {
        this.saleDao = saleDao;
        this.saleItemDao = saleItemDao;
        this.productDao = productDao;
        this.productService = productService;
        this.transactionTemplate = transactionTemplate;
    }

    public List<Product> getSellableProducts(Long userId) {
        return productService.getProducts(userId).stream()
                .filter(Product::active)
                .filter(p -> p.stock().signum() > 0)
                .toList();
    }

    public Sale createSale(Long userId, LocalDate date, List<SaleLine> lines) {
        if (date == null) {
            throw new IllegalArgumentException("Zadajte dátum predaja!");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Dátum predaja nemôže byť v budúcnosti!"
            );
        }
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("Pridajte aspoň jednu položku!");
        }

        Map<Long, SaleLine> merged = new LinkedHashMap<>();

        for (SaleLine line : lines) {
            if (line == null || line.product() == null
                    || line.product().id() == null) {
                throw new IllegalArgumentException("Vyberte produkt!");
            }
            if (line.quantity() == null || line.quantity().signum() <= 0) {
                throw new IllegalArgumentException(
                        "Množstvo musí byť väčšie ako 0!"
                );
            }
            if (line.unitPrice() == null || line.unitPrice().signum() < 0) {
                throw new IllegalArgumentException("Cena nesmie byť záporná!");
            }

            merged.merge(line.product().id(), line, (a, b) -> {
                if (a.unitPrice().compareTo(b.unitPrice()) != 0) {
                    throw new IllegalArgumentException(
                            "Rovnaký produkt musí mať v jednom predaji rovnakú cenu!"
                    );
                }
                return new SaleLine(
                        a.product(),
                        a.quantity().add(b.quantity()),
                        a.unitPrice()
                );
            });
        }

        return transactionTemplate.execute(status -> {
            Map<Long, Product> own = new HashMap<>();

            for (Product product : productService.getProducts(userId)) {
                own.put(product.id(), product);
            }

            for (SaleLine line : merged.values()) {
                Product product = own.get(line.product().id());

                if (product == null || !product.active()) {
                    throw new IllegalArgumentException(
                            "Produkt „" + line.product().name()
                                    + "“ nie je možné predať!"
                    );
                }
                if (line.unitPrice().compareTo(product.salePrice()) != 0) {
                    throw new IllegalArgumentException("Cena produktu „" + product.name()
                            + "“ sa zmenila. Vyprázdnite košík cez Zrušiť a pridajte produkty znova.");
                }
                if (line.quantity().compareTo(product.stock()) > 0) {
                    throw new IllegalArgumentException(
                            "Na sklade je iba "
                                    + product.stock().stripTrailingZeros().toPlainString()
                                    + " – " + product.name() + "!"
                    );
                }
            }

            Sale sale = saleDao.save(new Sale(null, userId, date));

            for (SaleLine line : merged.values()) {
                Product product = own.get(line.product().id());

                saleItemDao.save(new SaleItem(
                        null, sale.id(), product.id(),
                        line.quantity(), line.unitPrice(), product.avgCost()
                ));

                productDao.decreaseStock(product.id(), line.quantity());
            }

            return sale;
        });
    }
}