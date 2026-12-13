package sk.upjs.veggieprofit.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import sk.upjs.veggieprofit.Factory;
import sk.upjs.veggieprofit.Session;
import sk.upjs.veggieprofit.entity.Supplier;
import sk.upjs.veggieprofit.service.SupplierService;

import java.util.List;

public class SuppliersController {

    @FXML
    private TableView<Supplier> supplierTable;

    @FXML
    private TableColumn<Supplier, String> nameColumn;

    @FXML
    private TableColumn<Supplier, String> phoneColumn;

    @FXML
    private TableColumn<Supplier, String> emailColumn;

    @FXML
    private CheckBox showInactiveCheckBox;

    @FXML
    private TextField nameField;

    @FXML
    private TextField phoneField;

    @FXML
    private TextField emailField;

    @FXML
    private Button editButton;

    @FXML
    private Button toggleActiveButton;

    @FXML
    private Label messageLabel;

    private final SupplierService supplierService = Factory.INSTANCE.getSupplierService();

    @FXML
    void onAdd(ActionEvent event) {
        try {
            supplierService.create(currentUserId(), nameField.getText(), phoneField.getText(), emailField.getText());
            clearFields();
            loadSuppliers();
            showMessage("Dodávateľ bol pridaný.");
        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Nastala chyba, skúste znova.");
        }
    }

    @FXML
    void onEdit(ActionEvent event) {
        Supplier selected = supplierTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        try {
            supplierService.update(currentUserId(), selected.id(), nameField.getText(), phoneField.getText(), emailField.getText());
            clearFields();
            loadSuppliers();
            showMessage("Dodávateľ bol upravený.");
        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Nastala chyba, skúste znova.");
        }
    }

    @FXML
    void onToggleActive(ActionEvent event) {
        Supplier selected = supplierTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        try {
            if (selected.active()) {
                supplierService.deactivate(currentUserId(), selected.id());
                showMessage("Dodávateľ bol deaktivovaný.");
            } else {
                supplierService.activate(currentUserId(), selected.id());
                showMessage("Dodávateľ bol aktivovaný.");
            }
            clearFields();
            loadSuppliers();
        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Nastala chyba, skúste znova.");
        }
    }

    @FXML
    void onClose(ActionEvent event) {
        Stage stage = (Stage) supplierTable.getScene().getWindow();
        stage.close();
    }

    @FXML
    void initialize() {
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));
        phoneColumn.setCellValueFactory(c -> new SimpleStringProperty(orEmpty(c.getValue().phone())));
        emailColumn.setCellValueFactory(c -> new SimpleStringProperty(orEmpty(c.getValue().email())));

        //pri vybere sa udaje dodavatel'a skopiruju do policok a zapnu sa tlacidla
        supplierTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, selected) -> {
            if (selected != null) {
                nameField.setText(selected.name());
                phoneField.setText(orEmpty(selected.phone()));
                emailField.setText(orEmpty(selected.email()));
            }
            updateButtons(selected);
        });

        //pri zmene checkboxu sa zoznam znova nacita
        showInactiveCheckBox.selectedProperty().addListener((obs, oldValue, newValue) -> loadSuppliers());

        loadSuppliers();
        updateButtons(null);
    }

    private void loadSuppliers() {
        boolean showInactive = showInactiveCheckBox.isSelected();
        List<Supplier> suppliers = supplierService.getSuppliers(currentUserId()).stream().filter(s -> showInactive ? !s.active() : s.active()).toList();
        supplierTable.setItems(FXCollections.observableArrayList(suppliers));
        supplierTable.setPlaceholder(new Label(showInactive ? "Nemáte žiadnych neaktívnych dodávateľov." : "Zatiaľ nemáte žiadnych dodávateľov."));
    }

    private void updateButtons(Supplier selected) {
        editButton.setDisable(selected == null);
        toggleActiveButton.setDisable(selected == null);
        toggleActiveButton.setText(selected != null && !selected.active() ? "Aktivovať" : "Deaktivovať");
    }

    private void clearFields() {
        supplierTable.getSelectionModel().clearSelection();
        nameField.clear();
        phoneField.clear();
        emailField.clear();
    }

    private String orEmpty(String value) {
        return value == null ? "" : value;
    }

    private Long currentUserId() {
        return Session.INSTANCE.getCurrentUser().id();
    }

    private void showMessage(String text) {
        messageLabel.setText(text);
    }
}