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
import sk.upjs.veggieprofit.entity.Category;
import sk.upjs.veggieprofit.service.CategoryService;

public class CategoriesController {

    @FXML private ListView<Category> categoryList;
    @FXML private TextField nameField;
    @FXML private Button renameButton;
    @FXML private Label messageLabel;

    private final CategoryService categoryService = Factory.INSTANCE.getCategoryService();

    @FXML
    void onAdd(ActionEvent event) {
        try {
            categoryService.create(currentUserId(), nameField.getText());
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
        Category selected = categoryList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showMessage("Vyberte kategóriu, ktorú chcete premenovať.");
            return;
        }
        try {
            categoryService.rename(currentUserId(), selected.id(), nameField.getText());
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
        loadCategories();

        //ListView zobrazi nazov kategorie namiesto celeho objektu
        categoryList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Category category, boolean empty) {
                super.updateItem(category, empty);
                setText(empty || category == null ? null : category.name());
            }
        });
        //pri vybere sa nazov skopiruje do policka, predvolene kategorie sa premenovat' nedaju
        categoryList.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, selected) -> {
            if (selected != null) {
                nameField.setText(selected.name());
            }
            renameButton.setDisable(selected == null || Category.DEFAULTS.contains(selected.name()));
        });
        renameButton.setDisable(true);
    }

    private void loadCategories() {
        categoryList.setItems(FXCollections.observableArrayList(categoryService.getCategories(currentUserId())));
    }

    private Long currentUserId() {
        return Session.INSTANCE.getCurrentUser().id();
    }

    private void showMessage(String text) {
        messageLabel.setText(text);
    }
}