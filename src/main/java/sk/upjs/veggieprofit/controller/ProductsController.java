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
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.entity.Product;
import sk.upjs.veggieprofit.service.CategoryService;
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
    private final CategoryService categoryService = Factory.INSTANCE.getCategoryService();
    private static final Category ALL_CATEGORIES = new Category(null, null, "Všetky kategórie");
    private List<Product> allProducts = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();
    private final Map<Long, String> categoryNames = new HashMap<>();


    @FXML
    void onEdit(ActionEvent event) {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        if (openForm(selected)) {       //upravi produkt
            loadData();
            showSuccess("Produkt bol upravený.");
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
    void onOrder(ActionEvent event) {
        switchScene("/deliveries.fxml");
    }

    @FXML
    void onToggleActive(ActionEvent event) {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        try {                                       //deactivuje alebo aktivuje produkt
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

    @FXML
    void onWriteOff(ActionEvent event) {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        try {
            productService.writeOff(currentUserId(), selected.id());        //odpise produkt
            loadData();
            showSuccess("Odpísané: " + selected.name() + " " + formatQuantity(selected.stock()) + " kg.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nastala chyba, skúste znova.");
        }
    }

    @FXML
    void initialize() {
        welcomeLabel.setText(Session.INSTANCE.getCurrentUser().username());
        setupColumns();
        categoryFilter.setConverter(categoryConverter());       //comboBox zobrazi nazov kategorie namiesto celeho objektu

        //pri zmene kategorie alebo checkboxu sa tabul'ka znova vyfiltruje
        categoryFilter.valueProperty().addListener((obs, oldValue, newValue) -> applyFilter());
        showInactiveCheckBox.selectedProperty().addListener((obs, oldValue, newValue) -> applyFilter());

        //pri vybere riadku v tabul'ke sa zapnu alebo vypnu tlacidla
        productTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, selected) -> updateButtons(selected));

        loadData();
        updateButtons(null);

    }

    private void loadData() {
        Long userId = currentUserId();

        categories = categoryService.getCategories(userId);             //nacita kategorie a produkty z databazy a obnovi filter
        categoryNames.clear();
        for (Category category : categories) {
            categoryNames.put(category.id(), category.name());
        }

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

    private void applyFilter() {
        Category category = categoryFilter.getValue();
        boolean showInactive = showInactiveCheckBox.isSelected();

        List<Product> filtered = allProducts.stream()       //odfiltruje produkty podl'a kategorie a aktivnosti a zobrazi ich v tabul'ke
                .filter(p -> category == null || category.id() == null || category.id().equals(p.categoryId()))
                .filter(p -> showInactive ? !p.active() : p.active())
                .toList();

        if (showInactive) {
            productTable.setPlaceholder(new Label("Nemáte žiadne neaktívne produkty."));
        } else {
            productTable.setPlaceholder(new Label("Zatiaľ nemáte žiadne produkty. Pridáte ich cez Pridať produkty."));
        }

        productTable.setItems(FXCollections.observableArrayList(filtered));
    }

    //otvori formular produktu ako modalne okno a vrati true ak sa produkt ulozil
    private boolean openForm(Product product) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("/product-form.fxml"));
            Parent root = loader.load();

            ProductFormController controller = loader.getController();
            controller.setData(categories, product);

            Stage dialog = new Stage();
            dialog.setTitle("VeggieProfit");
            dialog.initOwner(productTable.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setResizable(false);
            dialog.setScene(new Scene(root));
            dialog.showAndWait();

            return controller.isSaved();
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nepodarilo sa otvoriť formulár!");
            return false;
        }
    }

    private void setupColumns() {
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));
        categoryColumn.setCellValueFactory(c -> new SimpleStringProperty(categoryNames.getOrDefault(c.getValue().categoryId(), "")));
        priceColumn.setCellValueFactory(c -> new SimpleStringProperty(formatPrice(c.getValue().salePrice())));
        avgCostColumn.setCellValueFactory(c -> {
            BigDecimal avgCost = c.getValue().avgCost();
            String text = avgCost.signum() == 0 ? "—" : formatPrice(avgCost);
            return new SimpleStringProperty(text);
        });
        stockColumn.setCellValueFactory(c -> new SimpleStringProperty(formatQuantity(c.getValue().stock())));
        minStockColumn.setCellValueFactory(c -> new SimpleStringProperty(formatQuantity(c.getValue().minStock())));
    }

    private void updateButtons(Product selected) {
        editButton.setDisable(selected == null);                //zapne alebo vypne tlacidla podl'a vybraneho produktu a nastavi text Aktivovat Deaktivovat
        toggleActiveButton.setDisable(selected == null);
        writeOffButton.setDisable(selected == null || selected.stock().signum() == 0);
        if (selected != null && !selected.active()) {
            toggleActiveButton.setText("Aktivovať");
        } else {
            toggleActiveButton.setText("Deaktivovať");
        }
    }

    private String formatPrice(BigDecimal price) {
        return price.setScale(2, RoundingMode.HALF_UP).toPlainString() + " €";      //naformatuje cenu na 2 desatinne miesta a prida €
    }

    private String formatQuantity(BigDecimal quantity) {
        return quantity.stripTrailingZeros().toPlainString();       //odstrani zbytocne nuly na konci
    }

    //urci ako sa kategoria zobrazi v ComboBoxe, zobrazi sa jej nazov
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

    private Long currentUserId() {
        return Session.INSTANCE.getCurrentUser().id();
    }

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