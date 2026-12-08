package sk.upjs.veggieprofit.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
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
import sk.upjs.veggieprofit.dao.CategoryDao;
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.entity.Product;
import sk.upjs.veggieprofit.service.ProductService;

public class ProductsController {

    @FXML
    private TableColumn<Product, String> avgCostColumn;

    @FXML
    private TableColumn<Product, String> categoryColumn;

    @FXML
    private ComboBox<Category> categoryFilter;

    @FXML
    private Button editButton;

    @FXML
    private Label messageLabel;

    @FXML
    private TableColumn<Product, String> minStockColumn;

    @FXML
    private TableColumn<Product, String> nameColumn;

    @FXML
    private TableColumn<Product, String> priceColumn;

    @FXML
    private TableView<Product> productTable;

    @FXML
    private CheckBox showInactiveCheckBox;

    @FXML
    private TableColumn<Product, String> stockColumn;

    @FXML
    private Button toggleActiveButton;

    @FXML
    private Button writeOffButton;

    @FXML
    private Label welcomeLabel;

    private final ProductService productService = Factory.INSTANCE.getProductService();
    private final CategoryDao categoryDao = Factory.INSTANCE.getCategoryDao();
    // Špeciálna "kategória" vo filtri, ktorá znamená: zobraz všetko
    private static final Category ALL_CATEGORIES = new Category(null,null,"Všetky kategórie");
    private List<Product> allProducts = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();
    // id kategórie -> názov (aby sme v tabuľke ukázali názov, nie číslo)
    private final Map<Long, String> categoryNames = new HashMap<>();



    // Otvorí formulár na úpravu vybraného produktu (tlačidlo Upraviť alebo dvojklik)
    @FXML
    void onEdit() {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        if (openForm(selected)) {
            loadData();
            showSuccess("Produkt bol upravený.");
        }
    }

    // Návrat do hlavného okna
    @FXML
    void onHome(ActionEvent event) {
        switchScene("/main.fxml");
    }

    // Odhlásenie a návrat na prihlasovaciu obrazovku
    @FXML
    void onLogout(ActionEvent event) {
        Session.INSTANCE.logout();
        switchScene("/login.fxml");
    }

    // Prechod do okna Dodávky (tam sa pridávajú nové produkty a dopĺňa zásoba)
    @FXML
    void onOrder(ActionEvent event) {
        switchScene("/deliveries.fxml");
    }

    // Deaktivuje aktívny produkt alebo znova aktivuje neaktívny
    @FXML
    void onToggleActive(ActionEvent event) {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        try {
            if (selected.active()) {
                productService.deactivate(currentUserId(), selected.id());
                showSuccess("Produkt bol deaktivovaný.");
            } else {
                productService.activate(currentUserId(), selected.id());
                showSuccess("Produkt bol aktivovaný.");
            }
            loadData();
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nastala chyba, skúste znova.");
        }
    }

    // Odpíše celú zásobu vybraného produktu (pokazený tovar) – vznikne výdavok "Odpis tovaru"
    @FXML
    void onWriteOff(ActionEvent event) {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        try {
            productService.writeOff(currentUserId(), selected.id());
            loadData();
            showSuccess("Odpísané: " + selected.name() + " " + formatQuantity(selected.stock()) + ".");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nastala chyba, skúste znova.");
        }
    }

    // Spustí sa pri otvorení okna: nastaví hlavičku, tabuľku, filtre a načíta dáta
    @FXML
    void initialize() {
        welcomeLabel.setText(Session.INSTANCE.getCurrentUser().username());
        setupColumns();
        categoryFilter.setConverter(categoryConverter());

        // Pri každej zmene filtra hneď prefiltrujeme tabuľku
        categoryFilter.valueProperty().addListener((obs, oldValue, newValue) -> applyFilter());
        showInactiveCheckBox.selectedProperty().addListener((obs, oldValue, newValue) -> applyFilter());

        // Pri výbere riadku upravíme tlačidlá
        productTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, selected) -> updateButtons(selected));

        // Dvojklik na riadok = Upraviť
        productTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2
                    && productTable.getSelectionModel().getSelectedItem() != null) {
                onEdit();
            }
        });

        loadData();
        updateButtons(null);

    }

    // Načíta kategórie a produkty prihláseného používateľa z databázy
    private void loadData() {
        Long userId = currentUserId();

        categories = categoryDao.findAllByUserId(userId);
        categoryNames.clear();
        for (Category category : categories) {
            categoryNames.put(category.id(), category.name());
        }

        // Filter kategórií: "Všetky kategórie" + kategórie používateľa
        Category selected = categoryFilter.getValue();
        List<Category> filterItems = new ArrayList<>();
        filterItems.add(ALL_CATEGORIES);
        filterItems.addAll(categories);
        categoryFilter.setItems(FXCollections.observableArrayList(filterItems));
        if (selected != null && filterItems.contains(selected)) {
            categoryFilter.setValue(selected);
        } else {
            categoryFilter.setValue(ALL_CATEGORIES);
        }

        allProducts = productService.getProducts(userId);
        applyFilter();
    }

    // Zobrazí v tabuľke iba produkty podľa filtra kategórie a zaškrtnutia "Iba neaktívne"
    private void applyFilter() {
        Category category = categoryFilter.getValue();
        boolean showInactive = showInactiveCheckBox.isSelected();

        List<Product> filtered = allProducts.stream()
                .filter(p -> category == null || category.id() == null
                        || category.id().equals(p.categoryId()))
                // Bez zaškrtnutia iba aktívne, so zaškrtnutím iba neaktívne
                .filter(p -> showInactive ? !p.active() : p.active())
                .toList();

        if (showInactive) {
            productTable.setPlaceholder(new Label("Nemáte žiadne neaktívne produkty."));
        } else {
            productTable.setPlaceholder(new Label("Zatiaľ nemáte žiadne produkty. Pridáte ich cez Pridať produkty."));
        }

        productTable.setItems(FXCollections.observableArrayList(filtered));
    }

    // Otvorí formulár produktu ako malé okno nad týmto oknom; vráti true, ak sa zmeny uložili
    private boolean openForm(Product product) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("/product-form.fxml"));
            Parent root = loader.load();

            ProductFormController controller = loader.getController();
            controller.setData(categories, product);

            Stage dialog = new Stage();
            dialog.setTitle("VeggieProfit");
            dialog.initOwner(productTable.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);   // kým je formulár otvorený, okno Produkty nereaguje
            dialog.setResizable(false);
            dialog.setScene(new Scene(root));
            dialog.showAndWait();                         // čaká, kým sa formulár zatvorí

            return controller.isSaved();
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nepodarilo sa otvoriť formulár!");
            return false;
        }
    }

    // Nastaví, čo sa zobrazuje v jednotlivých stĺpcoch tabuľky
    private void setupColumns() {
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));
        categoryColumn.setCellValueFactory(c -> new SimpleStringProperty(categoryNames.getOrDefault(c.getValue().categoryId(), "")));
        priceColumn.setCellValueFactory(c -> new SimpleStringProperty(formatPrice(c.getValue().salePrice())));
        // Priemerná nákupná cena – kým nebola žiadna dodávka, je 0, vtedy ukážeme pomlčku
        avgCostColumn.setCellValueFactory(c -> {
            BigDecimal avgCost = c.getValue().avgCost();
            String text = avgCost.signum() == 0 ? "—" : formatPrice(avgCost);
            return new SimpleStringProperty(text);
        });
        stockColumn.setCellValueFactory(c -> new SimpleStringProperty(formatQuantity(c.getValue().stock())));
        minStockColumn.setCellValueFactory(c -> new SimpleStringProperty(formatQuantity(c.getValue().minStock())));
    }

    // Zapne/vypne tlačidlá podľa toho, či je vybraný produkt
    private void updateButtons(Product selected) {
        editButton.setDisable(selected == null);
        toggleActiveButton.setDisable(selected == null);
        // Odpísať sa dá iba produkt, ktorý má niečo na sklade
        writeOffButton.setDisable(selected == null || selected.stock().signum() == 0);
        if (selected != null && !selected.active()) {
            toggleActiveButton.setText("Aktivovať");
        } else {
            toggleActiveButton.setText("Deaktivovať");
        }
    }

    // Cena na 2 desatinné miesta so znakom eura: 1.5 → "1.50 €"
    private String formatPrice(BigDecimal price) {
        return price.setScale(2, RoundingMode.HALF_UP).toPlainString() + " €";
    }

    // Množstvo bez zbytočných núl: 5.000 → "5", 2.500 → "2.5"
    private String formatQuantity(BigDecimal quantity) {
        return quantity.stripTrailingZeros().toPlainString();
    }

    // Aby ComboBox zobrazoval názov kategórie, a nie celý record
    private StringConverter<Category> categoryConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(Category category) {
                return category == null ? "" : category.name();
            }

            @Override
            public Category fromString(String text) {
                return null;
            }
        };
    }

    // id prihláseného používateľa
    private Long currentUserId() {
        return Session.INSTANCE.getCurrentUser().id();
    }

    // Vymení obsah okna za inú obrazovku
    private void switchScene(String fxml) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml));
            Stage stage = (Stage) productTable.getScene().getWindow();
            stage.setScene(new Scene(loader.load()));
            stage.sizeToScene();
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nepodarilo sa otvoriť okno!");
        }
    }

    // Zobrazí chybovú správu pod tabuľkou
    private void showError(String text) {
        messageLabel.getStyleClass().removeAll("message-success", "message-error");
        messageLabel.getStyleClass().add("message-error");
        messageLabel.setText(text);
    }

    // Zobrazí správu o úspechu pod tabuľkou
    private void showSuccess(String text) {
        messageLabel.getStyleClass().removeAll("message-success", "message-error");
        messageLabel.getStyleClass().add("message-success");
        messageLabel.setText(text);
    }
}