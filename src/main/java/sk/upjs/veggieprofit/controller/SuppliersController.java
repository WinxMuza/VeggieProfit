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

    @FXML private TableView<Supplier> supplierTable;
    @FXML private TableColumn<Supplier, String> nameColumn;
    @FXML private TableColumn<Supplier, String> phoneColumn;
    @FXML private TableColumn<Supplier, String> emailColumn;
    @FXML private CheckBox showInactiveCheckBox;
    @FXML private TextField nameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private Button editButton;
    @FXML private Button toggleActiveButton;
    @FXML private Label messageLabel;

    private final SupplierService supplierService = Factory.INSTANCE.getSupplierService();

    // Prida noveho dodavatela s udajmi z policok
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

    // Ulozi zmeny vybraneho dodavatela (nazov, telefon, email)
    @FXML
    void onEdit(ActionEvent event) {
        Supplier selected = supplierTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        try {
            supplierService.update(currentUserId(), selected.id(),
                    nameField.getText(), phoneField.getText(), emailField.getText());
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

    // Deaktivuje aktivneho dodavatela alebo znova aktivuje neaktivneho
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
        }
    }

    // Zavrie okno
    @FXML
    void onClose(ActionEvent event) {
        Stage stage = (Stage) supplierTable.getScene().getWindow();
        stage.close();
    }

    // Spusti sa pri otvoreni okna: nastavi tabulku, filter a nacita dodavatelov
    @FXML
    void initialize() {
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));
        // Prazdny telefon/email (null) zobrazime ako prazdne policko
        phoneColumn.setCellValueFactory(c -> new SimpleStringProperty(orEmpty(c.getValue().phone())));
        emailColumn.setCellValueFactory(c -> new SimpleStringProperty(orEmpty(c.getValue().email())));

        // Po kliknuti na dodavatela sa jeho udaje prenesu do policok (na upravu)
        supplierTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, selected) -> {
            if (selected != null) {
                nameField.setText(selected.name());
                phoneField.setText(orEmpty(selected.phone()));
                emailField.setText(orEmpty(selected.email()));
            }
            updateButtons(selected);
        });

        showInactiveCheckBox.selectedProperty().addListener((obs, oldValue, newValue) -> loadSuppliers());

        loadSuppliers();
        updateButtons(null);
    }

    // Nacita dodavatelov: bez zaskrtnutia iba aktivnych, so zaskrtnutim iba neaktivnych
    private void loadSuppliers() {
        boolean showInactive = showInactiveCheckBox.isSelected();
        List<Supplier> suppliers = supplierService.getSuppliers(currentUserId()).stream()
                .filter(s -> showInactive ? !s.active() : s.active())
                .toList();
        supplierTable.setItems(FXCollections.observableArrayList(suppliers));
        supplierTable.setPlaceholder(new Label(showInactive
                ? "Nemáte žiadnych neaktívnych dodávateľov."
                : "Zatiaľ nemáte žiadnych dodávateľov."));
    }

    // Upravit a Deaktivovat funguju iba, ked je vybrany dodavatel
    private void updateButtons(Supplier selected) {
        editButton.setDisable(selected == null);
        toggleActiveButton.setDisable(selected == null);
        toggleActiveButton.setText(selected != null && !selected.active() ? "Aktivovať" : "Deaktivovať");
    }

    // Vyprazdni policka a zrusi vyber v tabulke
    private void clearFields() {
        supplierTable.getSelectionModel().clearSelection();
        nameField.clear();
        phoneField.clear();
        emailField.clear();
    }

    // null -> prazdny text
    private String orEmpty(String value) {
        return value == null ? "" : value;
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