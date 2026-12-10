package sk.upjs.veggieprofit.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import sk.upjs.veggieprofit.App;
import sk.upjs.veggieprofit.Factory;
import sk.upjs.veggieprofit.Session;
import sk.upjs.veggieprofit.entity.AnalyticsCategoryExpense;
import sk.upjs.veggieprofit.entity.AnalyticsOverview;
import sk.upjs.veggieprofit.entity.AnalyticsProductSales;
import sk.upjs.veggieprofit.service.AnalyticsService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class AnalyticsController {

    @FXML
    private Label welcomeLabel;

    @FXML
    private DatePicker fromPicker;

    @FXML
    private DatePicker toPicker;

    @FXML
    private Label revenueTitleLabel;

    @FXML
    private Label revenueLabel;

    @FXML
    private Label grossProfitLabel;

    @FXML
    private Label expensesLabel;

    @FXML
    private Label netProfitLabel;

    @FXML
    private TableView<AnalyticsProductSales> topProductsTable;

    @FXML
    private TableColumn<AnalyticsProductSales, String> productColumn;

    @FXML
    private TableColumn<AnalyticsProductSales, String> quantityColumn;

    @FXML
    private TableColumn<AnalyticsProductSales, String> profitColumn;

    @FXML
    private TableView<AnalyticsCategoryExpense> expensesTable;

    @FXML
    private TableColumn<AnalyticsCategoryExpense, String> categoryColumn;

    @FXML
    private TableColumn<AnalyticsCategoryExpense, String> amountColumn;

    @FXML
    private Label messageLabel;

    private final AnalyticsService analyticsService = Factory.INSTANCE.getAnalyticsService();
    private boolean changingPeriod;

    // nastavi obdobie na tento mesiac
    @FXML
    void onThisMonth(ActionEvent event) {
        LocalDate today = LocalDate.now();
        setPeriod(today.withDayOfMonth(1), today);
    }

    // nastavi obdobie na cely minuly mesiac
    @FXML
    void onLastMonth(ActionEvent event) {
        LocalDate firstDay = LocalDate.now().minusMonths(1).withDayOfMonth(1);
        setPeriod(firstDay, firstDay.withDayOfMonth(firstDay.lengthOfMonth()));
    }

    // nastavi obdobie od zaciatku roka po dnes
    @FXML
    void onThisYear(ActionEvent event) {
        LocalDate today = LocalDate.now();
        setPeriod(today.withDayOfYear(1), today);
    }

    // navrat na hlavnu obrazovku
    @FXML
    void onHome(ActionEvent event) {
        switchScene("/main.fxml");
    }

    // odhlasenie pouzivatela
    @FXML
    void onLogout(ActionEvent event) {
        Session.INSTANCE.logout();
        switchScene("/login.fxml");
    }

    // nastavi okno po otvoreni: tento mesiac a nacitanie dat
    @FXML
    void initialize() {
        welcomeLabel.setText(Session.INSTANCE.getCurrentUser().username());
        setupColumns();
        topProductsTable.setPlaceholder(new Label("Za toto obdobie nie sú žiadne predaje."));
        expensesTable.setPlaceholder(new Label("Za toto obdobie nie sú žiadne výdavky."));

        fromPicker.valueProperty().addListener((obs, oldValue, newValue) -> loadData());
        toPicker.valueProperty().addListener((obs, oldValue, newValue) -> loadData());

        onThisMonth(null);
    }

    // zmeni oba datumy a data nacita len raz
    private void setPeriod(LocalDate from, LocalDate to) {
        changingPeriod = true;
        fromPicker.setValue(from);
        toPicker.setValue(to);
        changingPeriod = false;
        loadData();
    }

    // nacita prehlad a obe tabulky za zvolene obdobie
    private void loadData() {
        if (changingPeriod) {
            return;
        }
        LocalDate from = fromPicker.getValue();
        LocalDate to = toPicker.getValue();
        try {
            AnalyticsOverview overview = analyticsService.getOverview(currentUserId(), from, to);
            showOverview(overview);
            topProductsTable.getItems().setAll(analyticsService.getTopProducts(currentUserId(), from, to));
            expensesTable.getItems().setAll(analyticsService.getExpensesByCategory(currentUserId(), from, to));
            messageLabel.setText("");
        } catch (IllegalArgumentException e) {
            clearData();
            showError(e.getMessage());
        }
    }

    // vypise cisla do tabulky prehladu, cisty zisk zafarbi podla znamienka
    private void showOverview(AnalyticsOverview overview) {
        revenueTitleLabel.setText("Tržby (" + overview.saleCount() + " " + salesWord(overview.saleCount()) + ")");
        revenueLabel.setText(formatPrice(overview.revenue()));
        grossProfitLabel.setText(formatPrice(overview.grossProfit()));

        BigDecimal expenses = overview.expenses();
        expensesLabel.setText(expenses.signum() == 0 ? formatPrice(expenses) : "− " + formatPrice(expenses));

        BigDecimal net = overview.netProfit();
        netProfitLabel.getStyleClass().removeAll("profit-positive", "profit-negative");
        if (net.signum() < 0) {
            netProfitLabel.setText("− " + formatPrice(net.abs()));
            netProfitLabel.getStyleClass().add("profit-negative");
        } else {
            netProfitLabel.setText("+ " + formatPrice(net));
            netProfitLabel.getStyleClass().add("profit-positive");
        }
    }

    // vycisti prehlad a tabulky pri chybnom obdobi
    private void clearData() {
        revenueTitleLabel.setText("Tržby");
        revenueLabel.setText("");
        grossProfitLabel.setText("");
        expensesLabel.setText("");
        netProfitLabel.setText("");
        netProfitLabel.getStyleClass().removeAll("profit-positive", "profit-negative");
        topProductsTable.getItems().clear();
        expensesTable.getItems().clear();
    }

    // nastavi stlpce oboch tabuliek
    private void setupColumns() {
        productColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().productName()));
        quantityColumn.setCellValueFactory(c -> new SimpleStringProperty(formatQuantity(c.getValue().quantity()) + " kg"));
        profitColumn.setCellValueFactory(c -> new SimpleStringProperty(formatPrice(c.getValue().profit())));
        categoryColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().categoryName()));
        amountColumn.setCellValueFactory(c -> new SimpleStringProperty(formatPrice(c.getValue().amount())));
    }

    // spravny tvar slova podla poctu: 1 predaj, 2-4 predaje, 0 a 5+ predajov
    private String salesWord(int count) {
        if (count == 1) {
            return "predaj";
        }
        if (count >= 2 && count <= 4) {
            return "predaje";
        }
        return "predajov";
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
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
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
}