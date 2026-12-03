package tn.fss.vulntrack.client;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import tn.fss.vulntrack.model.Asset;
import tn.fss.vulntrack.model.Criticality;

/** Onglet « Actifs » : CRUD complet sur /assets (REST). */
final class AssetsTab extends Tab {

    private final TableView<Asset> table = new TableView<>();
    private final ComboBox<String> filter = new ComboBox<>();
    private final TextField search = new TextField();
    private final TextField hostname = new TextField();
    private final TextField ip = new TextField();
    private final TextField os = new TextField();
    private final TextField owner = new TextField();
    private final ComboBox<Criticality> criticality = new ComboBox<>();

    AssetsTab() {
        super("Actifs");
        setClosable(false);

        table.getColumns().add(Ui.<Asset>col("ID", Asset::getId, 50));
        table.getColumns().add(Ui.<Asset>col("Hostname", Asset::getHostname, 140));
        table.getColumns().add(Ui.<Asset>col("Adresse IP", Asset::getIp, 120));
        table.getColumns().add(Ui.<Asset>col("Système", Asset::getOs, 170));
        table.getColumns().add(Ui.<Asset>col("Criticité", Asset::getCriticality, 105));
        Ui.pills(table.getColumns().get(4));
        table.getColumns().add(Ui.<Asset>col("Responsable", Asset::getOwner, 150));
        table.getSelectionModel().selectedItemProperty().addListener((o, old, sel) -> {
            if (sel != null) fill(sel);
        });

        filter.getItems().addAll("(toutes)", "LOW", "MEDIUM", "HIGH");
        filter.getSelectionModel().selectFirst();
        filter.setOnAction(e -> refresh());
        search.setPromptText("Rechercher (nom, IP, responsable)");
        search.setPrefWidth(280);
        search.setOnAction(e -> refresh());
        Button refresh = new Button("Actualiser");
        refresh.getStyleClass().add("primary");
        refresh.setOnAction(e -> refresh());
        HBox top = new HBox(8, new Label("Criticité :"), filter, search, refresh);
        top.setPadding(new Insets(10));

        criticality.getItems().addAll(Criticality.values());
        criticality.setValue(Criticality.MEDIUM);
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
        VBox right = new VBox(10, new Label("Fiche actif"),
                Ui.form("Hostname", hostname, "Adresse IP", ip, "Système", os, "Criticité", criticality, "Responsable", owner),
                new HBox(8, add, update), new HBox(8, delete, clear));
        right.setPadding(new Insets(10));
        right.setPrefWidth(330);

        BorderPane root = new BorderPane(table);
        root.setTop(top);
        root.setRight(right);
        setContent(root);
    }

    void refresh() {
        String c = "(toutes)".equals(filter.getValue()) ? null : filter.getValue();
        String q = search.getText();
        Ui.async(() -> App.rest.assets(c, q), list -> {
            table.getItems().setAll(list);
            Ui.status(list.size() + " actif(s)");
        });
    }

    private void fill(Asset a) {
        hostname.setText(a.getHostname());
        ip.setText(a.getIp());
        os.setText(a.getOs());
        owner.setText(a.getOwner());
        criticality.setValue(a.getCriticality());
    }

    private void clearForm() {
        table.getSelectionModel().clearSelection();
        hostname.clear();
        ip.clear();
        os.clear();
        owner.clear();
        criticality.setValue(Criticality.MEDIUM);
    }

    private void save(boolean update) {
        Asset a = new Asset();
        a.setHostname(hostname.getText());
        a.setIp(ip.getText());
        a.setOs(os.getText().isBlank() ? null : os.getText());
        a.setOwner(owner.getText().isBlank() ? null : owner.getText());
        a.setCriticality(criticality.getValue());
        if (update) {
            Asset sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                Ui.status("Sélectionnez d'abord un actif dans le tableau");
                return;
            }
            Ui.async(() -> App.rest.updateAsset(sel.getId(), a), r -> done("Actif modifié : " + r.getHostname()));
        } else {
            Ui.async(() -> App.rest.createAsset(a), r -> done("Actif créé : " + r.getHostname() + " (id " + r.getId() + ")"));
        }
    }

    private void delete() {
        Asset sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            Ui.status("Sélectionnez d'abord un actif dans le tableau");
            return;
        }
        if (!Ui.confirm("Supprimer l'actif " + sel + " ?")) return;
        Ui.async(() -> {
            App.rest.deleteAsset(sel.getId());
            return true;
        }, ok -> done("Actif supprimé : " + sel.getHostname()));
    }

    private void done(String message) {
        clearForm();
        refresh();
        Ui.status(message);
    }
}
