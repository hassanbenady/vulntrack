package tn.fss.vulntrack.client;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Tab;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import tn.fss.vulntrack.model.Ticket;
import tn.fss.vulntrack.model.dto.TicketRequest;

/** Onglet « Tickets » : suivi des corrections (lecture, clôture/réouverture, suppression). */
final class TicketsTab extends Tab {

    private final TableView<Ticket> table = new TableView<>();

    TicketsTab() {
        super("Tickets");
        setClosable(false);

        table.getColumns().add(Ui.<Ticket>col("ID", Ticket::getId, 50));
        table.getColumns().add(Ui.<Ticket>col("Constat", t -> t.getFinding().getVulnerability().getCveId()
                + " sur " + t.getFinding().getAsset().getHostname(), 230));
        table.getColumns().add(Ui.<Ticket>col("Responsable", Ticket::getAssignee, 130));
        table.getColumns().add(Ui.<Ticket>col("Échéance", Ticket::getDueDate, 100));
        table.getColumns().add(Ui.<Ticket>col("Clôturé", t -> t.isClosed() ? "oui" : "non", 80));
        table.getColumns().add(Ui.<Ticket>col("Commentaire", Ticket::getComment, 420));

        Button refresh = new Button("Actualiser");
        refresh.getStyleClass().add("primary");
        Button toggle = new Button("Clôturer / rouvrir la sélection");
        Button delete = new Button("Supprimer la sélection");
        delete.getStyleClass().add("danger");
        refresh.setOnAction(e -> refresh());
        toggle.setOnAction(e -> toggleClosed());
        delete.setOnAction(e -> delete());
        HBox bar = new HBox(8, refresh, toggle, delete);
        bar.setPadding(new Insets(10));

        BorderPane root = new BorderPane(table);
        root.setTop(bar);
        setContent(root);
    }

    void refresh() {
        Ui.async(App.rest::tickets, list -> {
            table.getItems().setAll(list);
            Ui.status(list.size() + " ticket(s)");
        });
    }

    private Ticket selected() {
        Ticket t = table.getSelectionModel().getSelectedItem();
        if (t == null) Ui.status("Sélectionnez d'abord un ticket dans le tableau");
        return t;
    }

    private void toggleClosed() {
        Ticket t = selected();
        if (t == null) return;
        TicketRequest r = new TicketRequest();
        r.setAssignee(t.getAssignee());
        r.setDueDate(t.getDueDate());
        r.setComment(t.getComment());
        r.setClosed(!t.isClosed());
        Ui.async(() -> App.rest.updateTicket(t.getId(), r), u -> {
            refresh();
            Ui.status("Ticket " + u.getId() + (u.isClosed() ? " clôturé" : " rouvert"));
        });
    }

    private void delete() {
        Ticket t = selected();
        if (t == null) return;
        if (!Ui.confirm("Supprimer le ticket " + t.getId() + " ?")) return;
        Ui.async(() -> {
            App.rest.deleteTicket(t.getId());
            return true;
        }, ok -> {
            refresh();
            Ui.status("Ticket supprimé");
        });
    }
}
