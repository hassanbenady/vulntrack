package tn.fss.vulntrack.client;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.GridPane;
import tn.fss.vulntrack.client.soap.VulnTrackFault;

import java.net.ConnectException;
import java.net.http.HttpConnectTimeoutException;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Function;

/** Petits utilitaires d'interface : appels asynchrones, boîtes de dialogue d'erreur, colonnes de tableau. */
final class Ui {

    private static Label statusBar;

    private Ui() {
    }

    static void setStatusBar(Label label) {
        statusBar = label;
    }

    static void status(String text) {
        if (statusBar != null) {
            statusBar.setText(text);
        }
    }

    /** Exécute un appel réseau hors du thread JavaFX ; les erreurs s'affichent dans une boîte de dialogue. */
    static <T> void async(Callable<T> work, Consumer<T> onSuccess) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> error(task.getException()));
        Thread t = new Thread(task, "vulntrack-io");
        t.setDaemon(true);
        t.start();
    }

    static void error(Throwable ex) {
        String title = "Erreur";
        StringBuilder msg = new StringBuilder();
        if (ex instanceof ApiException api) {
            title = "Erreur " + api.getStatus() + (api.getStatus() >= 500 ? " (serveur)" : " (requête refusée)");
            msg.append(api.getMessage());
            if (api.getDetails().size() > 1) {
                api.getDetails().forEach(d -> msg.append("\n- ").append(d));
            }
        } else if (ex instanceof VulnTrackFault fault) {
            title = "SOAP Fault";
            msg.append(SoapClient.describe(fault));
        } else if (ex instanceof ConnectException || ex instanceof HttpConnectTimeoutException
                || ex.getCause() instanceof ConnectException) {
            title = "Service injoignable";
            msg.append("Impossible de joindre le service. Vérifiez qu'il est démarré (REST : 8080, SOAP : 8081).");
        } else {
            msg.append(ex.getMessage() == null ? ex.toString() : ex.getMessage());
        }
        status("Erreur : " + msg.toString().lines().findFirst().orElse(""));
        final String dialogTitle = title;
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR, msg.toString(), ButtonType.OK);
            alert.setTitle(dialogTitle);
            alert.setHeaderText(dialogTitle);
            alert.show();
        });
    }

    static boolean confirm(String question) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, question, ButtonType.YES, ButtonType.NO);
        alert.setHeaderText("Confirmation");
        return alert.showAndWait().filter(b -> b == ButtonType.YES).isPresent();
    }

    /** Colonne de tableau texte construite à partir d'une fonction d'accès. */
    static <S> TableColumn<S, String> col(String title, Function<S, Object> getter, double width) {
        TableColumn<S, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cell -> {
            Object v = getter.apply(cell.getValue());
            return new SimpleStringProperty(v == null ? "" : String.valueOf(v));
        });
        c.setPrefWidth(width);
        return c;
    }

    /** Affiche une colonne de niveau/sévérité (LOW, MEDIUM, HIGH, CRITICAL) sous forme de pastille colorée. */
    static <S, T> void pills(TableColumn<S, T> column) {
        column.setCellFactory(c -> new javafx.scene.control.TableCell<S, T>() {
            @Override
            protected void updateItem(T value, boolean empty) {
                super.updateItem(value, empty);
                String item = value == null ? null : String.valueOf(value);
                if (empty || item == null || item.isBlank()) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label pill = new Label(item);
                pill.getStyleClass().addAll("pill", "pill-" + item.toLowerCase());
                setGraphic(pill);
                setText(null);
            }
        });
    }

    /** Formulaire : une ligne par couple (libellé, champ). */
    static GridPane form(Object... labelAndField) {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));
        for (int i = 0, row = 0; i + 1 < labelAndField.length; i += 2, row++) {
            grid.add(new Label((String) labelAndField[i]), 0, row);
            Node field = (Node) labelAndField[i + 1];
            grid.add(field, 1, row);
        }
        return grid;
    }
}
