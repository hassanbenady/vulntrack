package tn.fss.vulntrack.client;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import tn.fss.vulntrack.model.Asset;
import tn.fss.vulntrack.model.Finding;
import tn.fss.vulntrack.model.FindingStatus;
import tn.fss.vulntrack.model.Vulnerability;
import tn.fss.vulntrack.model.dto.FindingRequest;
import tn.fss.vulntrack.model.dto.TicketRequest;

import java.time.LocalDate;

/** Onglet « Constats » : une vulnérabilité détectée sur un actif, changement de statut, création de ticket. */
final class FindingsTab extends Tab {

    private final TableView<Finding> table = new TableView<>();
    private final ComboBox<String> filter = new ComboBox<>();
    private final ComboBox<Asset> asset = new ComboBox<>();
    private final ComboBox<Vulnerability> vulnerability = new ComboBox<>();
    private final TextField port = new TextField();
    private final ComboBox<FindingStatus> newStatus = new ComboBox<>();

    FindingsTab() {
        super("Constats");
        setClosable(false);

        table.getColumns().add(Ui.<Finding>col("ID", Finding::getId, 50));
        table.getColumns().add(Ui.<Finding>col("Actif", f -> f.getAsset().getHostname(), 110));
        table.getColumns().add(Ui.<Finding>col("CVE", f -> f.getVulnerability().getCveId(), 115));
        table.getColumns().add(Ui.<Finding>col("Titre", f -> f.getVulnerability().getTitle(), 170));
        table.getColumns().add(Ui.<Finding>col("CVSS", f -> f.getVulnerability().getCvss(), 55));
        table.getColumns().add(Ui.<Finding>col("Sévérité", f -> f.getVulnerability().getSeverity(), 105));
        Ui.pills(table.getColumns().get(5));
        table.getColumns().add(Ui.<Finding>col("Statut", Finding::getStatus, 125));
        table.getColumns().add(Ui.<Finding>col("Port", Finding::getPort, 55));
        table.getColumns().add(Ui.<Finding>col("Détecté le", Finding::getDetectedAt, 90));
        table.getColumns().add(Ui.<Finding>col("Corrigé le", Finding::getFixedAt, 90));

        filter.getItems().add("(tous)");
        for (FindingStatus s : FindingStatus.values()) filter.getItems().add(s.name());
        filter.getSelectionModel().selectFirst();
        filter.setOnAction(e -> refresh());
        Button refresh = new Button("Actualiser");
        refresh.getStyleClass().add("primary");
        refresh.setOnAction(e -> refresh());
        HBox top = new HBox(8, new Label("Statut :"), filter, refresh);
        top.setPadding(new Insets(10));

        newStatus.getItems().addAll(FindingStatus.values());
        newStatus.setValue(FindingStatus.IN_PROGRESS);
        Button apply = new Button("Appliquer le statut");
        apply.getStyleClass().add("primary");
        apply.setOnAction(e -> changeStatus());
        Button ticket = new Button("Créer un ticket...");
        ticket.setOnAction(e -> createTicket());
        Button delete = new Button("Supprimer le constat");
        delete.getStyleClass().add("danger");
        delete.setOnAction(e -> delete());
        HBox actions = new HBox(8, new Label("Statut de la sélection :"), newStatus, apply, ticket, delete);
        actions.setPadding(new Insets(10));

        asset.setPrefWidth(200);
        vulnerability.setPrefWidth(200);
        port.setPromptText("optionnel");
        Button add = new Button("Ajouter le constat");
        add.getStyleClass().add("primary");
        add.setOnAction(e -> create());
        VBox right = new VBox(10, new Label("Nouveau constat"),
                Ui.form("Actif", asset, "Vulnérabilité", vulnerability, "Port", port), add);
        right.setPadding(new Insets(10));
        right.setPrefWidth(300);

        BorderPane root = new BorderPane(table);
        root.setTop(top);
        root.setRight(right);
        root.setBottom(actions);
        setContent(root);
    }

    void refresh() {
        String st = "(tous)".equals(filter.getValue()) ? null : filter.getValue();
        Ui.async(() -> App.rest.findings(st), list -> {
            table.getItems().setAll(list);
            Ui.status(list.size() + " constat(s)");
        });
        Ui.async(() -> App.rest.assets(null, null), list -> asset.getItems().setAll(list));
        Ui.async(() -> App.rest.vulnerabilities(null, null), list -> vulnerability.getItems().setAll(list));
    }

    private Finding selected() {
        Finding f = table.getSelectionModel().getSelectedItem();
        if (f == null) Ui.status("Sélectionnez d'abord un constat dans le tableau");
        return f;
    }

    private void create() {
        FindingRequest r = new FindingRequest();
        Asset a = asset.getValue();
        Vulnerability v = vulnerability.getValue();
        r.setAssetId(a == null ? null : a.getId());
        r.setVulnerabilityId(v == null ? null : v.getId());
        try {
            r.setPort(port.getText().isBlank() ? null : Integer.valueOf(port.getText().trim()));
        } catch (NumberFormatException e) {
            Ui.status("Erreur : le port doit être un entier");
            return;
        }
        Ui.async(() -> App.rest.createFinding(r), f -> {
            port.clear();
            refresh();
            Ui.status("Constat créé (id " + f.getId() + ")");
        });
    }

    private void changeStatus() {
        Finding f = selected();
        if (f == null) return;
        FindingStatus st = newStatus.getValue();
        Ui.async(() -> App.rest.changeStatus(f.getId(), st), r -> {
            refresh();
            Ui.status("Constat " + r.getId() + " : statut " + r.getStatus());
        });
    }

    private void delete() {
        Finding f = selected();
        if (f == null) return;
        if (!Ui.confirm("Supprimer le constat " + f.getVulnerability().getCveId() + " sur " + f.getAsset().getHostname()
                + " (et ses tickets) ?")) return;
        Ui.async(() -> {
            App.rest.deleteFinding(f.getId());
            return true;
        }, ok -> {
            refresh();
            Ui.status("Constat supprimé");
        });
    }

    private void createTicket() {
        Finding f = selected();
        if (f == null) return;
        TextField assignee = new TextField();
        DatePicker due = new DatePicker(LocalDate.now().plusDays(14));
        TextArea comment = new TextArea();
        comment.setPrefRowCount(3);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Nouveau ticket de correction");
        dialog.setHeaderText(f.getVulnerability().getCveId() + " sur " + f.getAsset().getHostname());
        dialog.getDialogPane().setContent(Ui.form("Responsable", assignee, "Échéance", due, "Commentaire", comment));
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
            TicketRequest r = new TicketRequest();
            r.setFindingId(f.getId());
            r.setAssignee(assignee.getText());
            r.setDueDate(due.getValue());
            r.setComment(comment.getText().isBlank() ? null : comment.getText());
            Ui.async(() -> App.rest.createTicket(r), t -> Ui.status("Ticket #" + t.getId() + " créé pour " + t.getAssignee()));
        });
    }
}
