package tn.fss.vulntrack.client;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import tn.fss.vulntrack.model.dto.AssetRisk;
import tn.fss.vulntrack.model.dto.StatsSummary;

import java.util.Map;

/** Onglet « Tableau de bord » : chiffres clés, répartition par sévérité et statut, actifs les plus risqués. */
final class DashboardTab extends Tab {

    private static final Map<String, String> SEVERITY_COLORS = Map.of(
            "CRITICAL", "#b71c1c", "HIGH", "#ef6c00", "MEDIUM", "#f9a825", "LOW", "#2e7d32");
    private static final Map<String, String> STATUS_COLORS = Map.of(
            "OPEN", "#c62828", "IN_PROGRESS", "#1565c0", "FIXED", "#2e7d32", "RISK_ACCEPTED", "#757575");

    private final Label assets = bigNumber();
    private final Label vulnerabilities = bigNumber();
    private final Label findings = bigNumber();
    private final Label open = bigNumber();
    private final PieChart severityChart = new PieChart();
    private final PieChart statusChart = new PieChart();
    private final TableView<AssetRisk> top = new TableView<>();

    DashboardTab() {
        super("Tableau de bord");
        setClosable(false);

        HBox cards = new HBox(16, card("Actifs", assets), card("Vulnérabilités", vulnerabilities),
                card("Constats", findings), card("Constats à traiter", open));

        severityChart.setTitle("Constats par sévérité");
        statusChart.setTitle("Constats par statut");
        severityChart.setLegendVisible(false);
        statusChart.setLegendVisible(false);
        HBox charts = new HBox(16, severityChart, statusChart);
        HBox.setHgrow(severityChart, Priority.ALWAYS);
        HBox.setHgrow(statusChart, Priority.ALWAYS);

        top.getColumns().add(Ui.<AssetRisk>col("Actif", AssetRisk::getHostname, 140));
        top.getColumns().add(Ui.<AssetRisk>col("Adresse IP", AssetRisk::getIp, 130));
        top.getColumns().add(Ui.<AssetRisk>col("Criticité", AssetRisk::getCriticality, 90));
        top.getColumns().add(Ui.<AssetRisk>col("Constats actifs", AssetRisk::getActiveFindings, 110));
        top.getColumns().add(Ui.<AssetRisk>col("Score de risque", AssetRisk::getRiskScore, 120));
        top.getColumns().add(Ui.<AssetRisk>col("Niveau", AssetRisk::getLevel, 100));
        top.setPrefHeight(230);
        top.setMinHeight(230);
        Ui.pills(top.getColumns().get(5));
        top.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Button refresh = new Button("Actualiser");
        refresh.setOnAction(e -> refresh());
        Label topTitle = new Label("Actifs les plus risqués  (risque = somme des CVSS x poids de criticité)");
        topTitle.getStyleClass().add("section-title");

        refresh.getStyleClass().add("primary");
        charts.getStyleClass().add("panel");
        charts.setMaxHeight(300);
        VBox root = new VBox(14, new HBox(refresh), cards, charts, topTitle, top);
        root.setPadding(new Insets(18));
        VBox.setVgrow(charts, Priority.ALWAYS);
        setContent(root);
    }

    void refresh() {
        Ui.async(App.rest::stats, this::show);
    }

    private void show(StatsSummary s) {
        assets.setText(String.valueOf(s.getAssets()));
        vulnerabilities.setText(String.valueOf(s.getVulnerabilities()));
        findings.setText(String.valueOf(s.getFindings()));
        open.setText(String.valueOf(s.getOpenFindings()));
        fill(severityChart, s.getBySeverity(), SEVERITY_COLORS);
        fill(statusChart, s.getByStatus(), STATUS_COLORS);
        top.getItems().setAll(s.getTopAssets());
        Ui.status("Tableau de bord actualisé");
    }

    private static void fill(PieChart chart, Map<String, Long> values, Map<String, String> colors) {
        var data = FXCollections.<PieChart.Data>observableArrayList();
        values.forEach((name, count) -> {
            if (count > 0) data.add(new PieChart.Data(name + " (" + count + ")", count));
        });
        chart.setData(data);
        Platform.runLater(() -> data.forEach(d -> {
            String key = d.getName().substring(0, d.getName().indexOf(" ("));
            if (d.getNode() != null) d.getNode().setStyle("-fx-pie-color: " + colors.getOrDefault(key, "#999999") + ";");
        }));
    }

    private static Label bigNumber() {
        Label l = new Label("-");
        l.getStyleClass().add("card-value");
        return l;
    }

    private static VBox card(String title, Label value) {
        Label t = new Label(title);
        t.getStyleClass().add("card-title");
        VBox box = new VBox(4, value, t);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("card");
        box.setPrefWidth(220);
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }
}
