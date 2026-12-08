package sk.upjs.veggieprofit.controller;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import sk.upjs.veggieprofit.App;
import sk.upjs.veggieprofit.Factory;
import sk.upjs.veggieprofit.Session;
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.entity.Product;
import sk.upjs.veggieprofit.service.CategoryService;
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
    private final CategoryService categoryService = Factory.INSTANCE.getCategoryService();

    // Upravovany produkt; null znamena, ze vytvarame novy
    private Product product;

    // Ci sa nieco ulozilo - zisti si to okno, ktore formular otvorilo
    private boolean saved = false;

    // Novo vytvoreny produkt (iba v rezime "Novy produkt"), aby ho okno Dodavky hned vybralo
    private Product savedProduct;

    // Zavrie formular bez ulozenia
    @FXML
    void onCancel(ActionEvent event) {
        close();
    }

    // Skontroluje cisla z policok a podla rezimu vytvori novy produkt alebo upravi existujuci
    @FXML
    void onSave(ActionEvent event) {
        try {
            BigDecimal price = parseNumber(priceField.getText(), "predajnú cenu");
            BigDecimal minStock = parseNumber(minStockField.getText(), "minimálnu zásobu");
            Category category = categoryCombo.getValue();
            Long categoryId = category == null ? null : category.id();
            Long userId = Session.INSTANCE.getCurrentUser().id();

            if (product == null) {
                // Rezim "Novy produkt": zasoba a priemerna cena zacinaju na 0
                savedProduct = productService.create(userId, categoryId, nameField.getText(), price, minStock);
            } else {
                // Rezim "Upravit produkt": zasoba a priemerna cena sa nemenia
                productService.update(userId, product.id(), categoryId, nameField.getText(), price, minStock);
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

    // Otvori okno kategorii; po zatvoreni znova nacita zoznam a ponecha vybranu kategoriu
    @FXML
    void onCategories(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("/categories.fxml"));
            Parent root = loader.load();

            Stage dialog = new Stage();
            dialog.setTitle("VeggieProfit");
            dialog.initOwner(nameField.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setResizable(false);
            dialog.setScene(new Scene(root));
            dialog.showAndWait();

            // Nove alebo premenovane kategorie
            Category selected = categoryCombo.getValue();
            categoryCombo.setItems(FXCollections.observableArrayList(
                    categoryService.getCategories(Session.INSTANCE.getCurrentUser().id())));
            if (selected != null) {
                for (Category c : categoryCombo.getItems()) {
                    if (c.id().equals(selected.id())) {
                        categoryCombo.setValue(c);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nepodarilo sa otvoriť okno kategórií!");
        }
    }

    // Spusti sa pri otvoreni formulara: ComboBox bude zobrazovat nazov kategorie, nie cely record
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

    // Vola okno, ktore formular otvorilo, hned po otvoreni:
    // naplni zoznam kategorii a podla parametra product nastavi rezim formulara
    public void setData(List<Category> categories, Product product) {
        this.product = product;
        categoryCombo.setItems(FXCollections.observableArrayList(categories));

        if (product == null) {
            // Novy produkt: prazdne polia, minimalna zasoba 0
            titleLabel.setText("Nový produkt");
            minStockField.setText("0");
        } else {
            // Uprava: predvyplnime udaje produktu a vyberieme jeho kategoriu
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

    // Ci sa po zatvoreni formulara nieco ulozilo (okno Produkty potom obnovi tabulku)
    public boolean isSaved() {
        return saved;
    }

    // Novo vytvoreny produkt, alebo null (pri uprave alebo zruseni)
    public Product getSavedProduct() {
        return savedProduct;
    }

    // Prevedie text z policka na cislo; akceptuje aj ciarku (1,49)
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

    // Zavrie okno formulara
    private void close() {
        Stage stage = (Stage) nameField.getScene().getWindow();
        stage.close();
    }

    // Zobrazi chybovu spravu pod polickami
    private void showError(String text) {
        messageLabel.getStyleClass().removeAll("message-success", "message-error");
        messageLabel.getStyleClass().add("message-error");
        messageLabel.setText(text);
    }
}