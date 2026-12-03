package tn.fss.vulntrack.client;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import tn.fss.vulntrack.model.Vulnerability;

/** Onglet « Vulnérabilités » : CRUD complet sur /vulnerabilities (la sévérité est calculée par le serveur). */
final class VulnerabilitiesTab extends Tab {

    private final TableView<Vulnerability> table = new TableView<>();
    private final ComboBox<String> filter = new ComboBox<>();
    private final TextField search = new TextField();
    private final TextField cveId = new TextField();
    private final TextField title = new TextField();
    private final TextArea description = new TextArea();
    private final TextField cvss = new TextField();

    VulnerabilitiesTab() {
        super("Vulnérabilités");
        setClosable(false);

        table.getColumns().add(Ui.<Vulnerability>col("ID", Vulnerability::getId, 50));
        table.getColumns().add(Ui.<Vulnerability>col("CVE", Vulnerability::getCveId, 120));
        table.getColumns().add(Ui.<Vulnerability>col("Titre", Vulnerability::getTitle, 230));
        table.getColumns().add(Ui.<Vulnerability>col("CVSS", Vulnerability::getCvss, 60));
        table.getColumns().add(Ui.<Vulnerability>col("Sévérité", Vulnerability::getSeverity, 105));
        Ui.pills(table.getColumns().get(4));
        table.getColumns().add(Ui.<Vulnerability>col("Description", Vulnerability::getDescription, 320));
        table.getSelectionModel().selectedItemProperty().addListener((o, old, sel) -> {
            if (sel != null) fill(sel);
        });

        filter.getItems().addAll("(toutes)", "LOW", "MEDIUM", "HIGH", "CRITICAL");
        filter.getSelectionModel().selectFirst();
        filter.setOnAction(e -> refresh());
        search.setPromptText("Rechercher (CVE ou titre)");
        search.setPrefWidth(280);
        search.setOnAction(e -> refresh());
        Button refresh = new Button("Actualiser");
        refresh.getStyleClass().add("primary");
        refresh.setOnAction(e -> refresh());
        HBox top = new HBox(8, new Label("Sévérité :"), filter, search, refresh);
        top.setPadding(new Insets(10));

        description.setPrefRowCount(4);
        description.setWrapText(true);
        cveId.setPromptText("CVE-2026-1234");
        cvss.setPromptText("0.0 à 10.0");
        Button add = new Button("Ajouter");
        add.getStyleClass().add("primary");
        Button update = new Button("Modifier la sélection");
        Button delete = new Button("Supprimer la sélection");
        delete.getStyleClass().add("danger");
        Button clear = new Button("Vider le formulaire");
        add.setOnAction(e -> save(false));
        update.setOnAction(e -> save(true));
        delete.setOnAction(e -> delete());
        clear.setOnAction(e -> clearForm());
        VBox right = new VBox(10, new Label("Fiche vulnérabilité"),
                Ui.form("CVE", cveId, "Titre", title, "CVSS", cvss, "Description", description),
                new HBox(8, add, update), new HBox(8, delete, clear));
        right.setPadding(new Insets(10));
        right.setPrefWidth(330);

        BorderPane root = new BorderPane(table);
        root.setTop(top);
        root.setRight(right);
        setContent(root);
    }

    void refresh() {
        String s = "(toutes)".equals(filter.getValue()) ? null : filter.getValue();
        String q = search.getText();
        Ui.async(() -> App.rest.vulnerabilities(s, q), list -> {
            table.getItems().setAll(list);
            Ui.status(list.size() + " vulnérabilité(s)");
        });
    }

    private void fill(Vulnerability v) {
        cveId.setText(v.getCveId());
        title.setText(v.getTitle());
        cvss.setText(String.valueOf(v.getCvss()));
        description.setText(v.getDescription());
    }

    private void clearForm() {
        table.getSelectionModel().clearSelection();
        cveId.clear();
        title.clear();
        cvss.clear();
        description.clear();
    }

    private void save(boolean update) {
        Vulnerability v = new Vulnerability();
        v.setCveId(cveId.getText());
        v.setTitle(title.getText());
        v.setDescription(description.getText().isBlank() ? null : description.getText());
        try {
            v.setCvss(cvss.getText().isBlank() ? null : Double.valueOf(cvss.getText().trim().replace(',', '.')));
        } catch (NumberFormatException e) {
            Ui.status("Erreur : le score CVSS doit être un nombre (ex. 7.5)");
            return;
        }
        if (update) {
            Vulnerability sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                Ui.status("Sélectionnez d'abord une vulnérabilité dans le tableau");
                return;
            }
            Ui.async(() -> App.rest.updateVulnerability(sel.getId(), v), r -> done("Vulnérabilité modifiée : " + r.getCveId()));
        } else {
            Ui.async(() -> App.rest.createVulnerability(v), r -> done("Vulnérabilité créée : " + r.getCveId()
                    + " (sévérité " + r.getSeverity() + ")"));
        }
    }

    private void delete() {
        Vulnerability sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            Ui.status("Sélectionnez d'abord une vulnérabilité dans le tableau");
            return;
        }
        if (!Ui.confirm("Supprimer " + sel.getCveId() + " ?")) return;
        Ui.async(() -> {
            App.rest.deleteVulnerability(sel.getId());
            return true;
        }, ok -> done("Vulnérabilité supprimée : " + sel.getCveId()));
    }

    private void done(String message) {
        clearForm();
        refresh();
        Ui.status(message);
    }
}
