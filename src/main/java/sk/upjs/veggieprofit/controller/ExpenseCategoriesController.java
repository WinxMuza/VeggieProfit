package sk.upjs.veggieprofit.controller;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import sk.upjs.veggieprofit.Factory;
import sk.upjs.veggieprofit.Session;
import sk.upjs.veggieprofit.entity.ExpenseCategory;
import sk.upjs.veggieprofit.service.ExpenseCategoryService;

public class ExpenseCategoriesController {

    @FXML private ListView<ExpenseCategory> categoryList;
    @FXML private TextField nameField;
    @FXML private Button renameButton;
    @FXML private Label messageLabel;

    private final ExpenseCategoryService expenseCategoryService =
            Factory.INSTANCE.getExpenseCategoryService();

    @FXML
    void onAdd(ActionEvent event) {
        try {
            expenseCategoryService.create(currentUserId(), nameField.getText());
            nameField.clear();
            loadCategories();
            showMessage("Kategória bola pridaná.");
        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Nastala chyba, skúste znova.");
        }
    }

    @FXML
    void onRename(ActionEvent event) {
        ExpenseCategory selected = categoryList.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage("Vyberte kategóriu, ktorú chcete premenovať.");
            return;
        }

        try {
            expenseCategoryService.rename(
                    currentUserId(), selected.id(), nameField.getText());

            nameField.clear();
            loadCategories();
            showMessage("Kategória bola premenovaná.");
        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Nastala chyba, skúste znova.");
        }
    }

    @FXML
    void onClose(ActionEvent event) {
        Stage stage = (Stage) nameField.getScene().getWindow();
        stage.close();
    }

    @FXML
    void initialize() {
        categoryList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(ExpenseCategory category, boolean empty) {
                super.updateItem(category, empty);
                setText(empty || category == null ? null : category.name());
            }
        });

        categoryList.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldValue, selected) -> {
                    if (selected != null) {
                        nameField.setText(selected.name());
                    }

                    renameButton.setDisable(selected == null
                            || ExpenseCategory.DEFAULTS.contains(selected.name()));
                });

        renameButton.setDisable(true);

        loadCategories();
    }

    private void loadCategories() {
        categoryList.setItems(FXCollections.observableArrayList(
                expenseCategoryService.getCategories(currentUserId())));
    }

    private Long currentUserId() {
        return Session.INSTANCE.getCurrentUser().id();
    }

    private void showMessage(String text) {
        messageLabel.setText(text);
    }
}