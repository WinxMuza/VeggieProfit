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

    @FXML
    private Label welcomeLabel;

    @FXML
    private ComboBox<ExpenseCategory> categoryCombo;

    @FXML
    private DatePicker datePicker;

    @FXML
    private TextField amountField;

    @FXML
    private TextField descriptionField;

    @FXML
    private TableView<Expense> expensesTable;

    @FXML
    private TableColumn<Expense, LocalDate> dateColumn;

    @FXML
    private TableColumn<Expense, String> categoryColumn;

    @FXML
    private TableColumn<Expense, String> descriptionColumn;

    @FXML
    private TableColumn<Expense, BigDecimal> amountColumn;

    @FXML
    private Label messageLabel;

    @FXML
    private Button editButton;

    @FXML
    private Button saveButton;

    private final ExpenseService expenseService = Factory.INSTANCE.getExpenseService();
    private final ExpenseCategoryService expenseCategoryService = Factory.INSTANCE.getExpenseCategoryService();
    private final Map<Long, String> categoryNames = new HashMap<>();
    //upravovany vydavok, null = rezim pridavania
    private Expense editingExpense;
    private FormValues addDraft;
    //hodnoty styroch policok formulara
    private record FormValues(Long categoryId, LocalDate date, String amount, String description) {}

    @FXML
    void initialize() {
        welcomeLabel.setText(Session.INSTANCE.getCurrentUser().username());
        datePicker.setValue(LocalDate.now());
        datePicker.setEditable(false);

        //Upravit je dostupne len pre vybrany vydavok, ktory nie je Odpis tovaru
        expensesTable.getSelectionModel().selectedItemProperty().addListener((obs, previous, selected) ->
                editButton.setDisable(!isEditable(selected)));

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

    //prida novy vydavok alebo ulozi zmeny upravovaneho podl'a rezimu
    @FXML
    void onSave(ActionEvent event) {
        ExpenseCategory category = categoryCombo.getValue();

        if (category == null) {
            showError("Vyberte kategóriu výdavku!");
            return;
        }

        try {
            BigDecimal amount = parseNumber(amountField.getText());

            LocalDate date = datePicker.getValue();
            String description = descriptionField.getText();
            if (editingExpense == null) {
                expenseService.create(currentUserId(), category.id(), date, amount, description);
            } else {
                expenseService.update(currentUserId(), editingExpense.id(), category.id(), date, amount, description);
            }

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
        //text spravy sa vyberie pred resetForm, lebo ten zrusi rezim upravy
        String confirmation = editingExpense == null ? "Výdavok bol uložený." : "Výdavok bol upravený.";
        resetForm();

        //obnovuje sa tabul'ka
        try {
            loadExpenses();
            showSuccess(confirmation);
        } catch (Exception e) {
            e.printStackTrace();
            showError("Výdavok bol uložený, ale zoznam sa nepodarilo obnoviť.");
        }
    }


    //kym sa nic neupravuje zacne upravu vybraneho vydavku inak upravu zrusi
    @FXML
    void onEditOrCancel(ActionEvent event) {
        if (editingExpense != null) {
            resetForm();
            return;
        }
        Expense selected = expensesTable.getSelectionModel().getSelectedItem();
        if (isEditable(selected)) {
            startEditing(selected);
        }
    }

    @FXML
    void onCategories(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("/expense-categories.fxml"));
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

    //zapamata si rozpisany novy vydavok, vyplni formular upravovanym vydavkom a prepne tlacidla do rezimu upravy
    private void startEditing(Expense expense) {
        ExpenseCategory category = categoryCombo.getValue();
        addDraft = new FormValues(category == null ? null : category.id(), datePicker.getValue(), amountField.getText(), descriptionField.getText());
        editingExpense = expense;
        fillForm(new FormValues(expense.expenseCategoryId(), expense.expenseDate(), expense.amount().toPlainString(), expense.description()));
        expensesTable.setDisable(true);
        saveButton.setText("Uložiť zmeny");
        editButton.setText("Zrušiť");
        messageLabel.setText("");
    }

    //vrati formular do rezimu pridavania a obnovi rozpisany novy vydavok
    private void resetForm() {
        editingExpense = null;
        fillForm(addDraft == null ? new FormValues(null, LocalDate.now(), "", "") : addDraft);
        addDraft = null;
        expensesTable.setDisable(false);
        expensesTable.getSelectionModel().clearSelection();
        saveButton.setText("Pridať výdavok");
        editButton.setText("Upraviť");
        messageLabel.setText("");
    }

    //vyplni styri policka hodnotami z FormValues
    private void fillForm(FormValues values) {
        selectCategory(values.categoryId());
        datePicker.setValue(values.date());
        amountField.setText(values.amount());
        descriptionField.setText(values.description());
    }

    //vydavok sa da upravit' ak je vybrany a nie je Odpis tovaru
    private boolean isEditable(Expense expense) {
        return expense != null && !ExpenseCategory.WRITE_OFF.equals(categoryNames.get(expense.expenseCategoryId()));
    }

    private void setupColumns() {
        dateColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().expenseDate()));
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        dateColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setText(empty || date == null ? null : date.format(formatter));
            }
        });
        categoryColumn.setCellValueFactory(c -> new SimpleStringProperty(categoryNames.getOrDefault(c.getValue().expenseCategoryId(), "")));
        descriptionColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().description()));
        amountColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().amount()));
    }

    private void loadCategories() {
        ExpenseCategory selected = categoryCombo.getValue();

        categoryNames.clear();

        for (ExpenseCategory category : expenseCategoryService.getCategories(currentUserId())) {
            categoryNames.put(category.id(), category.name());
        }

        categoryCombo.setValue(null);
        categoryCombo.setItems(FXCollections.observableArrayList(expenseService.getAvailableCategories(currentUserId())));

        if (selected != null) {
            selectCategory(selected.id());
        }
    }

    private void selectCategory(Long id) {
        for (ExpenseCategory category : categoryCombo.getItems()) {
            if (category.id().equals(id)) {
                categoryCombo.setValue(category);
                return;
            }
        }
        categoryCombo.setValue(null);
    }

    private void loadExpenses() {
        expensesTable.setItems(FXCollections.observableArrayList(expenseService.getExpenses(currentUserId())));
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
