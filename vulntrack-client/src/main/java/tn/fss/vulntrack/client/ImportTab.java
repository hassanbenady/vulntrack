package tn.fss.vulntrack.client;

import jakarta.xml.bind.JAXBException;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import tn.fss.vulntrack.client.soap.VulnTrackFault;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;

/**
 * Onglet « Import SOAP » : consomme le service SOAP (proxy généré à partir du WSDL).
 * Les SOAP Faults sont affichés en rouge avec leur code et leurs détails.
 */
final class ImportTab extends Tab {

    private static final String VALID_SAMPLE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <scanReport scanner="OpenVAS" date="2026-12-01">
              <host ip="192.168.1.10" hostname="web01">
                <finding cve="CVE-2024-3094" cvss="10.0" port="443"/>
                <finding cve="CVE-2023-4863" cvss="8.8" port="80"/>
              </host>
              <host ip="192.168.1.77" hostname="print-server">
                <finding cve="CVE-2021-34527" cvss="8.8" port="445"/>
              </host>
            </scanReport>
            """;

    private static final String INVALID_SAMPLE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <scanReport scanner="Metasploit" date="2026-12-01">
              <host ip="999.1.1.1" hostname="web01">
                <finding cve="CVE-24-1" cvss="9.8" port="443"/>
                <finding cve="CVE-2024-3094" cvss="11.5" port="70000"/>
              </host>
            </scanReport>
            """;

    private record Outcome(boolean ok, String text) {
    }

    private final TextArea xml = new TextArea();
    private final TextArea result = new TextArea();
    private final TextField ip = new TextField("192.168.1.10");

    ImportTab() {
        super("Import SOAP");
        setClosable(false);

        xml.getStyleClass().add("mono");
        xml.setText(VALID_SAMPLE);
        result.setEditable(false);
        result.setPrefRowCount(9);
        result.getStyleClass().add("mono");

        Button open = new Button("Ouvrir un fichier XML...");
        Button valid = new Button("Exemple valide");
        Button invalid = new Button("Exemple invalide");
        open.setOnAction(e -> openFile());
        valid.setOnAction(e -> xml.setText(VALID_SAMPLE));
        invalid.setOnAction(e -> xml.setText(INVALID_SAMPLE));

        Button validate = new Button("1. Valider (SOAP validateReport)");
        Button doImport = new Button("2. Importer (SOAP importScanReport)");
        validate.setOnAction(e -> run(this::validate));
        doImport.setOnAction(e -> run(this::importReport));

        Button risk = new Button("Risque de l'actif (getAssetRisk)");
        Button ranking = new Button("Classement (listAssetRisks)");
        risk.setOnAction(e -> run(this::risk));
        ranking.setOnAction(e -> run(this::ranking));

        Label hint = new Label("Rapport de scan XML (modifiable) envoyé au service SOAP : " + App.soap.getEndpoint());
        hint.getStyleClass().add("section-title");
        validate.getStyleClass().add("primary");
        doImport.getStyleClass().add("primary");
        VBox root = new VBox(8, hint, new HBox(8, open, valid, invalid), xml,
                new HBox(8, validate, doImport),
                new HBox(8, new Label("IP :"), ip, risk, ranking),
                new Label("Résultat de l'opération SOAP :"), result);
        VBox.setVgrow(xml, Priority.ALWAYS);
        root.setPadding(new Insets(18));
        setContent(root);
    }

    void refresh() {
        // rien à recharger : l'onglet n'affiche que le résultat des appels SOAP
    }

    private void run(Callable<Outcome> action) {
        Ui.async(action, o -> {
            result.setText(o.text());
            result.getStyleClass().removeAll("result-ok", "result-fail");
            result.getStyleClass().add(o.ok() ? "result-ok" : "result-fail");
            Ui.status(o.ok() ? "Opération SOAP réussie" : "Opération SOAP refusée (voir le résultat)");
        });
    }

    private Outcome validate() {
        var r = App.soap.validate(xml.getText());
        if (r.isValid()) {
            return new Outcome(true, "Document VALIDE selon le XSD du serveur.");
        }
        return new Outcome(false, "Document INVALIDE (" + r.getErrors().size() + " erreur(s)) :\n - "
                + String.join("\n - ", r.getErrors()));
    }

    private Outcome importReport() {
        try {
            var s = App.soap.importXml(xml.getText());
            return new Outcome(true, "Import réussi.\n"
                    + "  hôtes traités        : " + s.getHosts() + "\n"
                    + "  nouveaux actifs      : " + s.getNewAssets() + "\n"
                    + "  nouvelles vulnérabilités : " + s.getNewVulnerabilities() + "\n"
                    + "  nouveaux constats    : " + s.getNewFindings() + "\n"
                    + "  doublons ignorés     : " + s.getDuplicates());
        } catch (VulnTrackFault f) {
            return new Outcome(false, SoapClient.describe(f));
        } catch (JAXBException e) {
            return new Outcome(false, "XML illisible (document mal formé) : " + e.getMessage());
        }
    }

    private Outcome risk() {
        try {
            var r = App.soap.risk(ip.getText().trim());
            return new Outcome(true, r.getHostname() + " (" + r.getIp() + ")\n  criticité : " + r.getCriticality()
                    + "\n  constats actifs : " + r.getActiveFindings() + "\n  score de risque : " + r.getRiskScore()
                    + "\n  niveau : " + r.getLevel());
        } catch (VulnTrackFault f) {
            return new Outcome(false, SoapClient.describe(f));
        }
    }

    private Outcome ranking() {
        try {
            String text = App.soap.risks().stream()
                    .map(r -> String.format("%-14s %-15s score %6.1f  %s", r.getHostname(), r.getIp(), r.getRiskScore(), r.getLevel()))
                    .collect(Collectors.joining("\n"));
            return new Outcome(true, "Classement des actifs par risque :\n" + text);
        } catch (VulnTrackFault f) {
            return new Outcome(false, SoapClient.describe(f));
        }
    }

    private void openFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choisir un rapport de scan XML");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichiers XML", "*.xml"));
        File dir = new File("xml");
        if (!dir.isDirectory()) dir = new File("../xml");
        if (dir.isDirectory()) chooser.setInitialDirectory(dir);
        File file = chooser.showOpenDialog(getTabPane().getScene().getWindow());
        if (file == null) return;
        try {
            xml.setText(Files.readString(file.toPath(), StandardCharsets.UTF_8));
            Ui.status("Fichier chargé : " + file.getName());
        } catch (Exception e) {
            Ui.error(e);
        }
    }
}
