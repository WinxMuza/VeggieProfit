package sk.upjs.veggieprofit.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import sk.upjs.veggieprofit.App;
import sk.upjs.veggieprofit.Factory;
import sk.upjs.veggieprofit.Session;
import sk.upjs.veggieprofit.entity.Product;
import sk.upjs.veggieprofit.entity.Supplier;
import sk.upjs.veggieprofit.service.CategoryService;
import sk.upjs.veggieprofit.service.DeliveryLine;
import sk.upjs.veggieprofit.service.DeliveryService;
import sk.upjs.veggieprofit.service.SupplierService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;

public class DeliveriesController {

    @FXML
    private Label welcomeLabel;

    @FXML
    private ComboBox<Supplier> supplierCombo;

    @FXML
    private DatePicker datePicker;

    @FXML
    private ComboBox<Product> productCombo;

    @FXML
    private TextField quantityField;

    @FXML
    private TextField priceField;

    @FXML
    private TableView<DeliveryLine> cartTable;

    @FXML
    private TableColumn<DeliveryLine, String> productColumn;

    @FXML
    private TableColumn<DeliveryLine, String> quantityColumn;

    @FXML
    private TableColumn<DeliveryLine, String> priceColumn;

    @FXML
    private TableColumn<DeliveryLine, String> totalColumn;

    @FXML
    private Label totalLabel;

    @FXML
    private Label messageLabel;

    private final DeliveryService deliveryService = Factory.INSTANCE.getDeliveryService();
    private final SupplierService supplierService = Factory.INSTANCE.getSupplierService();
    private final CategoryService categoryService = Factory.INSTANCE.getCategoryService();
    private final ObservableList<DeliveryLine> cart = FXCollections.observableArrayList();

    //prida riadok do kosika
    @FXML
    void onAddLine(ActionEvent event) {
        Product product = productCombo.getValue();
        if (product == null) {
            showError("Vyberte produkt!");
            return;
        }
        boolean alreadyInCart = cart.stream().anyMatch(line -> line.product().id().equals(product.id()));
        if (alreadyInCart) {
            showError("Produkt už je v dodávke. Odoberte ho a pridajte znova.");
            return;
        }
        try {
            BigDecimal quantity = parseNumber(quantityField.getText());
            BigDecimal price = parseNumber(priceField.getText());
            cart.add(new DeliveryLine(product, quantity, price));
            quantityField.clear();
            updateTotal();
            showSuccess("");
        } catch (NumberFormatException e) {
            showError("Množstvo a cena musia byť čísla, napr. 2.5");
        }
    }

    @FXML
    void onRemoveLine(ActionEvent event) {
        DeliveryLine selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            cart.remove(selected);
            updateTotal();
        }
    }

    @FXML
    void onClearCart(ActionEvent event) {
        cart.clear();
        updateTotal();
    }

    //ulozi celu dodavku z kosika naraz
    @FXML
    void onSave(ActionEvent event) {
        Supplier supplier = supplierCombo.getValue();
        try {
            deliveryService.createDelivery(currentUserId(),
                    supplier == null ? null : supplier.id(),
                    datePicker.getValue(),
                    new ArrayList<>(cart));
            cart.clear();
            updateTotal();
            loadProducts(null);
            showSuccess("Dodávka bola uložená.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nastala chyba, skúste znova.");
        }
    }

    @FXML
    void onSuppliers(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("/suppliers.fxml"));
            Parent root = loader.load();

            Stage dialog = new Stage();
            dialog.setTitle("VeggieProfit");
            dialog.initOwner(cartTable.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setResizable(false);
            dialog.setScene(new Scene(root));
            dialog.showAndWait();

            loadSuppliers();
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nepodarilo sa otvoriť okno dodávateľov!");
        }
    }

    //otvori formular noveho produktu a po ulozeni ho hned vyberie v zozname
    @FXML
    void onNewProduct(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("/product-form.fxml"));
            Parent root = loader.load();

            ProductFormController controller = loader.getController();
            controller.setData(categoryService.getCategories(currentUserId()), null);

            Stage dialog = new Stage();
            dialog.setTitle("VeggieProfit");
            dialog.initOwner(cartTable.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setResizable(false);
            dialog.setScene(new Scene(root));
            dialog.showAndWait();

            Product created = controller.getSavedProduct();
            if (created != null) {
                loadProducts(created.id());
                showSuccess("Produkt bol vytvorený.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nepodarilo sa otvoriť formulár!");
        }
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

    @FXML
    void initialize() {
        welcomeLabel.setText(Session.INSTANCE.getCurrentUser().username());
        datePicker.setValue(LocalDate.now());

        supplierCombo.setConverter(supplierConverter());
        productCombo.setConverter(productConverter());

        //pri vybere produktu sa do ceny predvyplni jeho priemerna nakupna cena
        productCombo.valueProperty().addListener((obs, oldValue, p) -> {
            if (p != null && p.avgCost().signum() > 0) {
                priceField.setText(p.avgCost().setScale(2, RoundingMode.HALF_UP).toPlainString());
            } else {
                priceField.clear();
            }
        });

        cartTable.setItems(cart);
        cartTable.setPlaceholder(new Label("Pridajte produkty do dodávky."));
        setupColumns();
        loadSuppliers();
        loadProducts(null);
        updateTotal();
    }

    //nacita aktivnych dodavatel'ov a ponecha vybraneho
    private void loadSuppliers() {
        Supplier selected = supplierCombo.getValue();
        supplierCombo.setItems(FXCollections.observableArrayList(supplierService.getActiveSuppliers(currentUserId())));
        if (selected != null) {
            for (Supplier s : supplierCombo.getItems()) {
                if (s.id().equals(selected.id())) {
                    supplierCombo.setValue(s);
                }
            }
        }
    }

    //nacita produkty na objednanie, ak je zadane id, vyberie dany produkt
    private void loadProducts(Long selectId) {
        productCombo.setItems(FXCollections.observableArrayList(deliveryService.getOrderableProducts(currentUserId())));
        if (selectId != null) {
            for (Product p : productCombo.getItems()) {
                if (p.id().equals(selectId)) {
                    productCombo.setValue(p);
                }
            }
        }
    }

    private void setupColumns() {
        productColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().product().name()));
        quantityColumn.setCellValueFactory(c -> new SimpleStringProperty(formatQuantity(c.getValue().quantity())));
        priceColumn.setCellValueFactory(c -> new SimpleStringProperty(formatPrice(c.getValue().purchasePrice())));
        totalColumn.setCellValueFactory(c -> new SimpleStringProperty(formatPrice(c.getValue().total())));
    }

    private void updateTotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (DeliveryLine line : cart) {
            sum = sum.add(line.total());
        }
        totalLabel.setText("Spolu: " + formatPrice(sum));
    }

    //ako zobrazujeme dodavatel'ov v ComboBoxe
    private StringConverter<Supplier> supplierConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(Supplier s) {
                return s == null ? "" : s.name();
            }

            @Override
            public Supplier fromString(String text) {
                return null;
            }
        };
    }

    //ako zobrazujeme produkty v ComboBoxe
    private StringConverter<Product> productConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(Product p) {
                return p == null ? "" : p.name() + " (na sklade " + formatQuantity(p.stock()) + ")";
            }

            @Override
            public Product fromString(String text) {
                return null;
            }
        };
    }

    //prevedie text na cislo akceptuje aj ciarku
    private BigDecimal parseNumber(String text) {
        if (text == null || text.isBlank()) {
            throw new NumberFormatException();
        }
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