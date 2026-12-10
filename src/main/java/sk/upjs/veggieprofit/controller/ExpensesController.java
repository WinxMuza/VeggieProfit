package sk.upjs.veggieprofit.controller;

import javafx.beans.property.SimpleObjectProperty;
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
import sk.upjs.veggieprofit.entity.Expense;
import sk.upjs.veggieprofit.entity.ExpenseCategory;
import sk.upjs.veggieprofit.service.ExpenseCategoryService;
import sk.upjs.veggieprofit.service.ExpenseService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

public class ExpensesController {

    @FXML private Label welcomeLabel;
    @FXML private ComboBox<ExpenseCategory> categoryCombo;
    @FXML private DatePicker datePicker;
    @FXML private TextField amountField;
    @FXML private TextField descriptionField;
    @FXML private TableView<Expense> expensesTable;
    @FXML private TableColumn<Expense, LocalDate> dateColumn;
    @FXML private TableColumn<Expense, String> categoryColumn;
    @FXML private TableColumn<Expense, String> descriptionColumn;
    @FXML private TableColumn<Expense, BigDecimal> amountColumn;
    @FXML private Label messageLabel;

    private final ExpenseService expenseService = Factory.INSTANCE.getExpenseService();
    private final ExpenseCategoryService expenseCategoryService =
            Factory.INSTANCE.getExpenseCategoryService();

    private final Map<Long, String> categoryNames = new HashMap<>();

    @FXML
    void initialize() {
        welcomeLabel.setText(Session.INSTANCE.getCurrentUser().username());
        datePicker.setValue(LocalDate.now());
        datePicker.setEditable(false);

        categoryCombo.setConverter(categoryConverter());

        setupColumns();
        expensesTable.setPlaceholder(new Label("Zatiaľ nemáte žiadne výdavky."));

        loadCategories();
        loadExpenses();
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
    void onAdd(ActionEvent event) {
        ExpenseCategory category = categoryCombo.getValue();

        if (category == null) {
            showError("Vyberte kategóriu výdavku!");
            return;
        }

        try {
            BigDecimal amount = parseNumber(amountField.getText());

            expenseService.create(
                    currentUserId(),
                    category.id(),
                    datePicker.getValue(),
                    amount,
                    descriptionField.getText()
            );

        } catch (NumberFormatException e) {
            showError("Zadajte platnú sumu, napr. 150,00!");
            return;
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
            return;
        } catch (Exception e) {
            e.printStackTrace();
            showError("Nepodarilo sa uložiť výdavok!");
            return;
        }

        amountField.clear();
        descriptionField.clear();
        categoryCombo.setValue(null);
        datePicker.setValue(LocalDate.now());

        try {
            loadExpenses();
            showSuccess("Výdavok bol uložený.");
        } catch (Exception e) {
            e.printStackTrace();
            showError("Výdavok bol uložený, ale zoznam sa nepodarilo obnoviť.");
        }
    }

    @FXML
    void onCategories(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    App.class.getResource("/expense-categories.fxml"));
            Parent root = loader.load();

            Stage dialog = new Stage();
            dialog.setTitle("VeggieProfit");
            dialog.initOwner(expensesTable.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setResizable(false);
            dialog.setScene(new Scene(root));
            dialog.showAndWait();

            loadCategories();
            expensesTable.refresh();

        } catch (Exception e) {
            e.printStackTrace();
            showError("Nepodarilo sa otvoriť alebo obnoviť kategórie výdavkov!");
        }
    }

    private void setupColumns() {
        dateColumn.setCellValueFactory(c ->
                new SimpleObjectProperty<>(c.getValue().expenseDate()));

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");

        dateColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setText(empty || date == null ? null : date.format(formatter));
            }
        });

        categoryColumn.setCellValueFactory(c ->
                new SimpleStringProperty(categoryNames.getOrDefault(
                        c.getValue().expenseCategoryId(), "")));

        descriptionColumn.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().description()));

        amountColumn.setCellValueFactory(c ->
                new SimpleObjectProperty<>(c.getValue().amount()));
    }

    private void loadCategories() {
        ExpenseCategory selected = categoryCombo.getValue();

        categoryNames.clear();

        for (ExpenseCategory category :
                expenseCategoryService.getCategories(currentUserId())) {
            categoryNames.put(category.id(), category.name());
        }

        categoryCombo.setValue(null);
        categoryCombo.setItems(FXCollections.observableArrayList(
                expenseService.getAvailableCategories(currentUserId())));

        if (selected != null) {
            for (ExpenseCategory category : categoryCombo.getItems()) {
                if (category.id().equals(selected.id())) {
                    categoryCombo.setValue(category);
                    break;
                }
            }
        }
    }

    private void loadExpenses() {
        expensesTable.setItems(FXCollections.observableArrayList(
                expenseService.getExpenses(currentUserId())));
    }

    private StringConverter<ExpenseCategory> categoryConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(ExpenseCategory category) {
                return category == null ? "" : category.name();
            }

            @Override
            public ExpenseCategory fromString(String text) {
                return null;
            }
        };
    }

    private BigDecimal parseNumber(String text) {
        return new BigDecimal(text.trim().replace(',', '.'));
    }

    private Long currentUserId() {
        return Session.INSTANCE.getCurrentUser().id();
    }

    private void switchScene(String fxml) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml));
            Stage stage = (Stage) expensesTable.getScene().getWindow();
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