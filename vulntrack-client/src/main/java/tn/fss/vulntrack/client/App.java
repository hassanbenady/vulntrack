package tn.fss.vulntrack.client;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Interface graphique JavaFX de VulnTrack (remplace la console).
 * Elle consomme le service REST (JSON) pour la gestion et le service SOAP (proxy généré) pour l'import.
 * Adresses configurables : VULNTRACK_REST_URL (défaut http://localhost:8080/api)
 * et VULNTRACK_SOAP_URL (défaut http://localhost:8081/vulntrack/scan).
 */
public class App extends Application {

    static RestClient rest;
    static SoapClient soap;

    private static String env(String name, String fallback) {
        String v = System.getProperty(name, System.getenv(name));
        return (v == null || v.isBlank()) ? fallback : v;
    }

    @Override
    public void start(Stage stage) {
        rest = new RestClient(env("VULNTRACK_REST_URL", "http://localhost:8080/api"));
        soap = new SoapClient(env("VULNTRACK_SOAP_URL", "http://localhost:8081/vulntrack/scan"));

        DashboardTab dashboard = new DashboardTab();
        AssetsTab assets = new AssetsTab();
        VulnerabilitiesTab vulnerabilities = new VulnerabilitiesTab();
        FindingsTab findings = new FindingsTab();
        TicketsTab tickets = new TicketsTab();
        ImportTab importTab = new ImportTab();

        TabPane tabs = new TabPane(dashboard, assets, vulnerabilities, findings, tickets, importTab);
        refreshOnSelect(dashboard, dashboard::refresh);
        refreshOnSelect(assets, assets::refresh);
        refreshOnSelect(vulnerabilities, vulnerabilities::refresh);
        refreshOnSelect(findings, findings::refresh);
        refreshOnSelect(tickets, tickets::refresh);

        Label status = new Label("Prêt");
        Ui.setStatusBar(status);
        Label endpoints = new Label("REST : " + rest.getBase() + "   |   SOAP : " + soap.getEndpoint());
        endpoints.getStyleClass().add("footer-endpoints");
        status.getStyleClass().add("footer-status");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox footer = new HBox(10, status, spacer, endpoints);
        footer.getStyleClass().add("footer");

        Label title = new Label("VulnTrack");
        title.getStyleClass().add("app-title");
        Label subtitle = new Label("Gestion des vulnérabilités \u00b7 SOAP + REST + MySQL");
        subtitle.getStyleClass().add("app-subtitle");
        Label live = new Label("\u25cf  Services connectés");
        live.getStyleClass().add("badge-live");
        Region hs = new Region();
        HBox.setHgrow(hs, Priority.ALWAYS);
        VBox titles = new VBox(2, title, subtitle);
        HBox header = new HBox(12, titles, hs, live);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        header.getStyleClass().add("app-header");

        BorderPane root = new BorderPane(tabs);
        root.setTop(header);
        root.setBottom(footer);
        stage.setTitle("VulnTrack - gestion des vulnérabilités (SOAP + REST)");
        Scene scene = new Scene(root, 1180, 760);
        scene.getStylesheets().add(App.class.getResource("/theme.css").toExternalForm());
        stage.setScene(scene);
        stage.show();
        try { // VULNTRACK_TAB=n : onglet affiché au démarrage (0 = tableau de bord)
            tabs.getSelectionModel().select(Integer.parseInt(env("VULNTRACK_TAB", "0")));
        } catch (NumberFormatException ignored) {
            // onglet par défaut
        }
        dashboard.refresh();
    }

    private static void refreshOnSelect(Tab tab, Runnable refresh) {
        tab.setOnSelectionChanged(e -> {
            if (tab.isSelected()) refresh.run();
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}
