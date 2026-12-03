package tn.fss.vulntrack.xmldemo;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * Critère A1 : XML, XSD et XPath avec JAXP, sur le domaine de VulnTrack (rapports de scan).
 *   1. le document est-il bien formé ?                 (DocumentBuilder)
 *   2. respecte-t-il le schéma (types, restrictions) ? (SchemaFactory / Validator)
 *   3. interrogation par des requêtes XPath            (XPath)
 * Lancement : mvn -pl xml-demo exec:exec
 */
public class XmlDemo {

    public static void main(String[] args) throws Exception {
        Schema schema = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI).newSchema(resource("scan-report.xsd"));

        System.out.println("=== 1) Document VALIDE : scan-report.xml");
        Document doc = parse("scan-report.xml");
        System.out.println("bien formé : oui (élément racine <" + doc.getDocumentElement().getNodeName() + ">)");
        report(validate(schema, "scan-report.xml"));

        System.out.println();
        System.out.println("=== 2) Document INVALIDE : scan-report-invalid.xml");
        parse("scan-report-invalid.xml");
        System.out.println("bien formé : oui (mais il viole le schéma)");
        report(validate(schema, "scan-report-invalid.xml"));

        System.out.println();
        System.out.println("=== 3) Requêtes XPath sur scan-report.xml");
        XPath xpath = XPathFactory.newInstance().newXPath();
        number(xpath, doc, "nombre total de constats", "count(//finding)");
        number(xpath, doc, "CVSS moyen", "sum(//finding/@cvss) div count(//finding)");
        nodes(xpath, doc, "CVE critiques (CVSS >= 9)", "//finding[@cvss >= 9]/@cve");
        nodes(xpath, doc, "CVE de la machine 192.168.1.10", "//host[@ip='192.168.1.10']/finding/@cve");
        nodes(xpath, doc, "machines ayant un constat CVSS > 7", "//host[finding[@cvss > 7]]/@hostname");
        nodes(xpath, doc, "machines avec plusieurs constats", "//host[count(finding) > 1]/@hostname");
        nodes(xpath, doc, "machines sans aucun constat", "//host[not(finding)]/@hostname");
        nodes(xpath, doc, "machines exposant le port 22 (SSH)", "//finding[@port=22]/../@hostname");
        nodes(xpath, doc, "scanner et date du rapport", "/scanReport/@*");
    }

    private static URL resource(String name) {
        URL url = XmlDemo.class.getResource("/" + name);
        if (url == null) throw new IllegalStateException("Ressource introuvable : " + name);
        return url;
    }

    /** Analyse syntaxique : lève une exception si le document n'est pas bien formé. */
    private static Document parse(String name) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true); // anti-XXE
        DocumentBuilder builder = factory.newDocumentBuilder();
        try (InputStream in = resource(name).openStream()) {
            return builder.parse(in);
        } catch (SAXException e) {
            System.out.println("document MAL FORMÉ : " + e.getMessage());
            throw e;
        }
    }

    /** Validation par le XSD : retourne toutes les erreurs (liste vide = document valide). */
    private static List<String> validate(Schema schema, String name) throws IOException {
        List<String> errors = new ArrayList<>();
        Validator validator = schema.newValidator();
        validator.setErrorHandler(new ErrorHandler() {
            public void warning(SAXParseException e) {
            }

            public void error(SAXParseException e) {
                errors.add("ligne " + e.getLineNumber() + " : " + e.getMessage());
            }

            public void fatalError(SAXParseException e) throws SAXException {
                throw e;
            }
        });
        try (InputStream in = resource(name).openStream()) {
            validator.validate(new StreamSource(in));
        } catch (SAXException e) {
            errors.add(e.getMessage());
        }
        return errors;
    }

    private static void report(List<String> errors) {
        if (errors.isEmpty()) {
            System.out.println("conforme au XSD : OUI");
            return;
        }
        System.out.println("conforme au XSD : NON (" + errors.size() + " erreur(s))");
        errors.forEach(e -> System.out.println("  - " + e));
    }

    private static void number(XPath xpath, Document doc, String label, String expr) throws Exception {
        Double value = (Double) xpath.evaluate(expr, doc, XPathConstants.NUMBER);
        System.out.printf("%-42s %-48s -> %s%n", label, expr, value % 1 == 0 ? String.valueOf(value.longValue()) : String.format("%.2f", value));
    }

    private static void nodes(XPath xpath, Document doc, String label, String expr) throws Exception {
        NodeList list = (NodeList) xpath.evaluate(expr, doc, XPathConstants.NODESET);
        List<String> values = new ArrayList<>();
        for (int i = 0; i < list.getLength(); i++) {
            Node n = list.item(i);
            values.add(n.getNodeValue() != null ? n.getNodeValue() : n.getTextContent());
        }
        System.out.printf("%-42s %-48s -> %s%n", label, expr, values);
    }
}
