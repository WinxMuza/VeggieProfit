package sk.upjs.veggieprofit.controller;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import sk.upjs.veggieprofit.App;
import sk.upjs.veggieprofit.Factory;
import sk.upjs.veggieprofit.Session;
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.entity.Product;
import sk.upjs.veggieprofit.entity.User;
import sk.upjs.veggieprofit.service.CategoryService;
import sk.upjs.veggieprofit.service.ProductService;

public class MainController {

    @FXML
    private TableColumn<Product, String > categoryColumn;

    @FXML
    private TableView<Product> lowStockTable;

    @FXML
    private TableColumn<Product, String> minStockColumn;

    @FXML
    private TableColumn<Product, String> missingColumn;

    @FXML
    private TableColumn<Product, String> nameColumn;

    @FXML
    private TableColumn<Product, String> stockColumn;

    @FXML
    private Label welcomeLabel;

    private final ProductService productService = Factory.INSTANCE.getProductService();
    private final CategoryService categoryService = Factory.INSTANCE.getCategoryService();
    private final Map<Long, String> categoryNames = new HashMap<>();

    @FXML
    void onLogout(ActionEvent event) {
        Session.INSTANCE.logout();
        switchScene("/login.fxml");
    }

    @FXML
    void onProducts(ActionEvent event) {
        switchScene("/products.fxml");
    }

    @FXML
    void onDeliveries(ActionEvent event) {
        switchScene("/deliveries.fxml");
    }

    @FXML
    void onSales(ActionEvent event) {
        switchScene("/sales.fxml");
    }

    @FXML
    void onExpenses(ActionEvent event) { switchScene("/expenses.fxml"); }

    @FXML
    void onAnalytics(ActionEvent event) {
        switchScene("/analytics.fxml");
    }

    @FXML
    void initialize() {
        User user = Session.INSTANCE.getCurrentUser();
        welcomeLabel.setText(user.username());

        for (Category category : categoryService.getCategories(user.id())) {
            categoryNames.put(category.id(), category.name());      //zapisujeme do mapy id a meno kategory aby tabulkf ukazala nazov kategorie
        }

        lowStockTable.setItems(FXCollections.observableArrayList(productService.getLowStockProducts(user.id())));
        lowStockTable.setPlaceholder(new Label("Všetky produkty majú dostatočnú zásobu"));
        setupColumns();

    }
    //co a ako sa zobrazuje v jednotlivych stlpcoch
    private void setupColumns() {
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));
        categoryColumn.setCellValueFactory(c -> new SimpleStringProperty(categoryNames.getOrDefault(c.getValue().categoryId(), "")));
        stockColumn.setCellValueFactory(c -> new SimpleStringProperty(format(c.getValue().stock())));
        minStockColumn.setCellValueFactory(c -> new SimpleStringProperty(format(c.getValue().minStock())));
        missingColumn.setCellValueFactory(c -> new SimpleStringProperty(format(c.getValue().minStock().subtract(c.getValue().stock()))));
    }

    private String format(BigDecimal number) {
        return number.stripTrailingZeros().toPlainString();     //mnozstvo bez zbytocnych nul
    }

    private void switchScene(String fxml) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml));
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setScene(new Scene(loader.load()));
            stage.sizeToScene();
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}