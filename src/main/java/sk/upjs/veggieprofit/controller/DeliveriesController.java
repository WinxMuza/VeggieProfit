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

    @FXML private Label welcomeLabel;
    @FXML private ComboBox<Supplier> supplierCombo;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<Product> productCombo;
    @FXML private TextField quantityField;
    @FXML private TextField priceField;
    @FXML private TableView<DeliveryLine> cartTable;
    @FXML private TableColumn<DeliveryLine, String> productColumn;
    @FXML private TableColumn<DeliveryLine, String> quantityColumn;
    @FXML private TableColumn<DeliveryLine, String> priceColumn;
    @FXML private TableColumn<DeliveryLine, String> totalColumn;
    @FXML private Label totalLabel;
    @FXML private Label messageLabel;

    private final DeliveryService deliveryService = Factory.INSTANCE.getDeliveryService();
    private final SupplierService supplierService = Factory.INSTANCE.getSupplierService();
    private final CategoryService categoryService = Factory.INSTANCE.getCategoryService();

    // Polozky novej dodavky, kym nie su ulozene
    private final ObservableList<DeliveryLine> cart = FXCollections.observableArrayList();

    // Prida polozku do dodavky (do databazy sa este nic neuklada)
    @FXML
    void onAddLine(ActionEvent event) {
        Product product = productCombo.getValue();
        if (product == null) {
            showError("Vyberte produkt!");
            return;
        }
        // Jeden produkt iba raz v dodavke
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

    // Odoberie vybranu polozku z dodavky
    @FXML
    void onRemoveLine(ActionEvent event) {
        DeliveryLine selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            cart.remove(selected);
            updateTotal();
        }
    }

    // Vyprazdni celu dodavku
    @FXML
    void onClearCart(ActionEvent event) {
        cart.clear();
        updateTotal();
    }

    // Ulozi celu dodavku cez DeliveryService (zvysi zasoby a prepocita priemerne ceny)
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
            loadProducts(null);   // zmenili sa zasoby a priemerne ceny
            showSuccess("Dodávka bola uložená.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nastala chyba, skúste znova.");
        }
    }

    // Otvori okno Dodavatelia; po zatvoreni znova nacita zoznam (novi, upraveni, deaktivovani)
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

            loadSuppliers(null);   // vybrany dodavatel ostane vybrany (ak je stale aktivny)
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nepodarilo sa otvoriť okno dodávateľov!");
        }
    }

    // Novy produkt: otvori formular produktu a po ulozeni produkt hned vyberie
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

    // Navrat do hlavneho okna
    @FXML
    void onHome(ActionEvent event) {
        switchScene("/main.fxml");
    }

    // Odhlasenie a navrat na prihlasovaciu obrazovku
    @FXML
    void onLogout(ActionEvent event) {
        Session.INSTANCE.logout();
        switchScene("/login.fxml");
    }

    // Spusti sa pri otvoreni okna: nastavi hlavicku, zoznamy, tabulku a nacita data
    @FXML
    void initialize() {
        welcomeLabel.setText(Session.INSTANCE.getCurrentUser().username());
        datePicker.setValue(LocalDate.now());

        supplierCombo.setConverter(supplierConverter());
        productCombo.setConverter(productConverter());

        // Po vybere produktu predvyplnime jeho priemernu nakupnu cenu (ak uz nejaku ma)
        productCombo.valueProperty().addListener((obs, oldValue, p) -> {
            if (p != null && p.avgCost().signum() > 0) {
                priceField.setText(p.avgCost().setScale(2, RoundingMode.HALF_UP).toPlainString());
            } else {
                priceField.clear();
            }
        });

        setupColumns();
        cartTable.setItems(cart);
        cartTable.setPlaceholder(new Label("Pridajte produkty do dodávky."));

        loadSuppliers(null);
        loadProducts(null);
        updateTotal();
    }

    // Nacita aktivnych dodavatelov; ak je zadane id, toho vyberie, inak ponecha vyber
    private void loadSuppliers(Long selectId) {
        Supplier selected = supplierCombo.getValue();
        supplierCombo.setItems(FXCollections.observableArrayList(
                supplierService.getActiveSuppliers(currentUserId())));
        Long idToSelect = selectId != null ? selectId : (selected == null ? null : selected.id());
        for (Supplier s : supplierCombo.getItems()) {
            if (s.id().equals(idToSelect)) {
                supplierCombo.setValue(s);
            }
        }
    }

    // Nacita aktivne produkty; ak je zadane id, ten produkt vyberie
    private void loadProducts(Long selectId) {
        productCombo.setItems(FXCollections.observableArrayList(
                deliveryService.getOrderableProducts(currentUserId())));
        if (selectId != null) {
            for (Product p : productCombo.getItems()) {
                if (p.id().equals(selectId)) {
                    productCombo.setValue(p);
                }
            }
        }
    }

    // Nastavi, co sa zobrazuje v stlpcoch tabulky
    private void setupColumns() {
        productColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().product().name()));
        quantityColumn.setCellValueFactory(c -> new SimpleStringProperty(formatQuantity(c.getValue().quantity())));
        priceColumn.setCellValueFactory(c -> new SimpleStringProperty(formatPrice(c.getValue().purchasePrice())));
        totalColumn.setCellValueFactory(c -> new SimpleStringProperty(formatPrice(c.getValue().total())));
    }

    // Prepocita celkovu sumu dodavky
    private void updateTotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (DeliveryLine line : cart) {
            sum = sum.add(line.total());
        }
        totalLabel.setText("Spolu: " + formatPrice(sum));
    }

    // ComboBox dodavatelov zobrazi nazov dodavatela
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

    // ComboBox produktov zobrazi nazov a zasobu: "Jablko (na sklade 20)"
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

    // Text z policka na cislo; akceptuje aj ciarku (2,5)
    private BigDecimal parseNumber(String text) {
        if (text == null || text.isBlank()) {
            throw new NumberFormatException();
        }
        return new BigDecimal(text.trim().replace(',', '.'));
    }

    // Cena na 2 desatinne miesta so znakom eura
    private String formatPrice(BigDecimal price) {
        return price.setScale(2, RoundingMode.HALF_UP).toPlainString() + " €";
    }

    // Mnozstvo bez zbytocnych nul
    private String formatQuantity(BigDecimal quantity) {
        return quantity.stripTrailingZeros().toPlainString();
    }

    // id prihlaseneho pouzivatela
    private Long currentUserId() {
        return Session.INSTANCE.getCurrentUser().id();
    }

    // Vymeni obsah okna za inu obrazovku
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

    // Zobrazi chybovu spravu
    private void showError(String text) {
        messageLabel.getStyleClass().removeAll("message-success", "message-error");
        messageLabel.getStyleClass().add("message-error");
        messageLabel.setText(text);
    }

    // Zobrazi spravu o uspechu
    private void showSuccess(String text) {
        messageLabel.getStyleClass().removeAll("message-success", "message-error");
        messageLabel.getStyleClass().add("message-success");
        messageLabel.setText(text);
    }
}