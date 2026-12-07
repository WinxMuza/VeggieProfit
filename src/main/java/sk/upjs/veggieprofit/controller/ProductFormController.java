package sk.upjs.veggieprofit.controller;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import sk.upjs.veggieprofit.Factory;
import sk.upjs.veggieprofit.Session;
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.entity.Product;
import sk.upjs.veggieprofit.service.ProductService;

import java.math.BigDecimal;
import java.util.List;


public class ProductFormController {

    @FXML
    private ComboBox<Category> categoryCombo;

    @FXML
    private Label messageLabel;

    @FXML
    private TextField minStockField;

    @FXML
    private TextField nameField;

    @FXML
    private TextField priceField;

    @FXML
    private Label titleLabel;

    private final ProductService productService = Factory.INSTANCE.getProductService();
    private Product product;
    private boolean saved = false;

    @FXML
    void onCancel(ActionEvent event) {
        close();
    }

    @FXML
    void onSave(ActionEvent event) {
        try {
            BigDecimal price = parseNumber(priceField.getText(), "predajnú cenu");
            BigDecimal minStock = parseNumber(minStockField.getText(), "minimálnu zásobu");
            Category category = categoryCombo.getValue();
            Long categoryId = category == null ? null : category.id();
            Long userId = Session.INSTANCE.getCurrentUser().id();

            if (product == null) {
                productService.create(userId, categoryId, nameField.getText(), price, minStock);
            } else {
                productService.update(userId, product.id(), categoryId,
                        nameField.getText(), price, minStock);
            }
            saved = true;
            close();
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nastala chyba pri ukladaní!");
        }
    }

    @FXML
    void initialize() {
        categoryCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Category category) {
                return category == null ? "" : category.name();
            }

            @Override
            public Category fromString(String text) {
                return null;
            }
        });

    }

    public void setData(List<Category> categories, Product product) {
        this.product = product;
        categoryCombo.setItems(FXCollections.observableArrayList(categories));

        if (product == null) {
            titleLabel.setText("Nový produkt");
            minStockField.setText("0");
        } else {
            titleLabel.setText("Upraviť produkt");
            nameField.setText(product.name());
            priceField.setText(product.salePrice().toPlainString());
            minStockField.setText(product.minStock().stripTrailingZeros().toPlainString());
            for (Category category : categories) {
                if (category.id().equals(product.categoryId())) {
                    categoryCombo.setValue(category);
                }
            }
        }
    }

    public boolean isSaved() {
        return saved;
    }

    private BigDecimal parseNumber(String text, String what) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Zadajte " + what + "!");
        }
        try {
            return new BigDecimal(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Zadajte " + what + " ako číslo, napr. 1.49");
        }
    }

    private void close() {
        Stage stage = (Stage) nameField.getScene().getWindow();
        stage.close();
    }

    private void showError(String text) {
        messageLabel.getStyleClass().removeAll("message-success", "message-error");
        messageLabel.getStyleClass().add("message-error");
        messageLabel.setText(text);
    }

}
