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

    // Prida novu kategoriu s nazvom z policka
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

    // Premenuje vybranu kategoriu na nazov z policka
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

    // Zavrie okno
    @FXML
    void onClose(ActionEvent event) {
        Stage stage = (Stage) nameField.getScene().getWindow();
        stage.close();
    }

    // Spusti sa pri otvoreni okna: nastavi zoznam a nacita kategorie
    @FXML
    void initialize() {
        // Zoznam zobrazi nazov kategorie, nie cely record
        categoryList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Category category, boolean empty) {
                super.updateItem(category, empty);
                setText(empty || category == null ? null : category.name());
            }
        });

        // Po kliknuti na kategoriu sa jej nazov prenesie do policka;predvolene kategorie sa premenovat nedaju, preto tlacidlo vypneme
        categoryList.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, selected) -> {
            if (selected != null) {
                nameField.setText(selected.name());
            }
            renameButton.setDisable(selected == null || Category.DEFAULTS.contains(selected.name()));
        });
        renameButton.setDisable(true);

        loadCategories();
    }

    // Nacita kategorie prihlaseneho pouzivatela do zoznamu
    private void loadCategories() {
        categoryList.setItems(FXCollections.observableArrayList(
                categoryService.getCategories(currentUserId())));
    }

    // id prihlaseneho pouzivatela
    private Long currentUserId() {
        return Session.INSTANCE.getCurrentUser().id();
    }

    // Zobrazi spravu pod tlacidlami
    private void showMessage(String text) {
        messageLabel.setText(text);
    }
}