package sk.upjs.veggieprofit.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import sk.upjs.veggieprofit.App;
import sk.upjs.veggieprofit.Factory;
import sk.upjs.veggieprofit.Session;
import sk.upjs.veggieprofit.entity.Product;
import sk.upjs.veggieprofit.service.SaleLine;
import sk.upjs.veggieprofit.service.SaleService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;

public class SalesController {

    @FXML
    private Label welcomeLabel;

    @FXML
    private DatePicker datePicker;

    @FXML
    private ComboBox<Product> productCombo;

    @FXML
    private TextField quantityField;

    @FXML
    private Label priceLabel;

    @FXML
    private TableView<SaleLine> cartTable;

    @FXML
    private TableColumn<SaleLine, String> nameColumn;

    @FXML
    private TableColumn<SaleLine, String> quantityColumn;

    @FXML
    private TableColumn<SaleLine, String> priceColumn;

    @FXML
    private TableColumn<SaleLine, String> totalColumn;

    @FXML
    private Label totalLabel;

    @FXML
    private Label messageLabel;

    private final SaleService saleService = Factory.INSTANCE.getSaleService();
    private final ObservableList<SaleLine> cart = FXCollections.observableArrayList();

    @FXML
    void initialize() {
        welcomeLabel.setText(Session.INSTANCE.getCurrentUser().username());
        datePicker.setValue(LocalDate.now());

        //ako zobrazujeme produkty v ComboBoxe
        productCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Product product) {
                return product == null ? "" : product.name()
                        + " (na sklade " + formatQuantity(product.stock()) + ")";
            }

            @Override
            public Product fromString(String text) {
                return null;
            }
        });

        //pri vybere produktu sa zobrazi jeho predajna cena z katalogu
        productCombo.valueProperty().addListener((obs, oldValue, product) ->
                priceLabel.setText(product == null ? "—" : formatPrice(product.salePrice())));

        setupColumns();
        cartTable.setItems(cart);
        cartTable.setPlaceholder(new Label("Pridajte produkty do predaja."));
        loadProducts();
        updateTotal();
    }

    @FXML
    void onHome(ActionEvent event) {
        switchScene("/main.fxml");
    }

    @FXML
    void onLogout(ActionEvent event) {
        Session.INSTANCE.logout();
        switchScene("/login.fxml");
    }

    //prida riadok do kosika
    @FXML
    void onAddLine(ActionEvent event) {
        Product product = productCombo.getValue();
        if (product == null) {
            showError("Vyberte produkt!");
            return;
        }

        try {
            BigDecimal quantity = parseNumber(quantityField.getText());
            if (quantity.signum() <= 0) {
                showError("Množstvo musí byť väčšie ako 0!");
                return;
            }
            cart.add(new SaleLine(product, quantity, product.salePrice()));
            quantityField.clear();
            messageLabel.setText("");
            updateTotal();
        } catch (NumberFormatException e) {
            showError("Zadajte množstvo ako číslo, napr. 2,5.");
        }
    }

    @FXML
    void onRemoveLine(ActionEvent event) {
        SaleLine selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            cart.remove(selected);
            updateTotal();
        }
    }

    @FXML
    void onClearCart(ActionEvent event) {
        cart.clear();
        loadProducts();
        updateTotal();
        messageLabel.setText("");
    }

    //ulozi cely predaj z kosika naraz, pri chybe kosik zostane
    @FXML
    void onSave(ActionEvent event) {
        try {
            saleService.createSale(currentUserId(), datePicker.getValue(), new ArrayList<>(cart));
            cart.clear();
            updateTotal();
            loadProducts();
            showSuccess("Predaj bol uložený.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nastala chyba, skúste znova.");
        }
    }

    private void setupColumns() {
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().product().name()));
        quantityColumn.setCellValueFactory(c -> new SimpleStringProperty(formatQuantity(c.getValue().quantity())));
        priceColumn.setCellValueFactory(c -> new SimpleStringProperty(formatPrice(c.getValue().unitPrice())));
        totalColumn.setCellValueFactory(c -> new SimpleStringProperty(formatPrice(c.getValue().total())));
    }

    private void loadProducts() {
        productCombo.setValue(null);
        productCombo.setItems(FXCollections.observableArrayList(saleService.getSellableProducts(currentUserId())));
    }

    private void updateTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (SaleLine line : cart) {
            total = total.add(line.total());
        }
        totalLabel.setText("Spolu: " + formatPrice(total));
    }

    private BigDecimal parseNumber(String text) {
        return new BigDecimal(text.trim().replace(',', '.'));
    }

    private String formatPrice(BigDecimal price) {
        return price.setScale(2, RoundingMode.HALF_UP).toPlainString() + " €";
    }

    private String formatQuantity(BigDecimal quantity) {
        return quantity.stripTrailingZeros().toPlainString();
    }

    private Long currentUserId() {
        return Session.INSTANCE.getCurrentUser().id();
    }

    private void switchScene(String fxml) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml));
            Stage stage = (Stage) cartTable.getScene().getWindow();
            stage.setScene(new Scene(loader.load()));
            stage.sizeToScene();
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nepodarilo sa otvoriť okno!");
        }
    }

    private void showError(String text) {
        messageLabel.getStyleClass().removeAll("message-success", "message-error");
        messageLabel.getStyleClass().add("message-error");
        messageLabel.setText(text);
    }

    private void showSuccess(String text) {
        messageLabel.getStyleClass().removeAll("message-success", "message-error");
        messageLabel.getStyleClass().add("message-success");
        messageLabel.setText(text);
    }
}