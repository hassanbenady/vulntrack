package tn.fss.vulntrack.business;

import jakarta.persistence.EntityManager;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import tn.fss.vulntrack.model.Asset;
import tn.fss.vulntrack.model.Criticality;
import tn.fss.vulntrack.model.Finding;
import tn.fss.vulntrack.model.FindingStatus;
import tn.fss.vulntrack.model.Severity;
import tn.fss.vulntrack.model.Vulnerability;
import tn.fss.vulntrack.model.dto.ImportSummary;
import tn.fss.vulntrack.model.dto.ValidationResult;
import tn.fss.vulntrack.model.xml.Host;
import tn.fss.vulntrack.model.xml.ScanFinding;
import tn.fss.vulntrack.model.xml.ScanReport;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Import des rapports de scan : validation par le XSD (xml/scan-report.xsd) puis
 * enregistrement des actifs, vulnérabilités et constats. Appelé par le service SOAP.
 */
public class ScanImportService {

    private static JAXBContext context;
    private static Schema schema;

    private static synchronized JAXBContext context() throws JAXBException {
        if (context == null) {
            context = JAXBContext.newInstance(ScanReport.class);
        }
        return context;
    }

    private static synchronized Schema schema() throws SAXException {
        if (schema == null) {
            URL xsd = ScanImportService.class.getResource("/xsd/scan-report.xsd");
            if (xsd == null) {
                throw new IllegalStateException("XSD introuvable dans le classpath : /xsd/scan-report.xsd");
            }
            SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            schema = factory.newSchema(xsd);
        }
        return schema;
    }

    /** Valide un document XML (texte) par rapport au XSD, sans rien enregistrer. */
    public ValidationResult validateXml(String xml) {
        List<String> errors = new ArrayList<>();
        if (Validators.isBlank(xml)) {
            errors.add("Le document XML est vide");
            return new ValidationResult(false, errors);
        }
        try {
            Validator validator = schema().newValidator();
            // protection contre les attaques XXE : aucune ressource externe
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            validator.setErrorHandler(new ErrorHandler() {
                @Override
                public void warning(SAXParseException e) {
                }

                @Override
                public void error(SAXParseException e) {
                    errors.add(format(e));
                }

                @Override
                public void fatalError(SAXParseException e) throws SAXException {
                    errors.add("XML mal formé - " + format(e));
                    throw e;
                }
            });
            validator.validate(new StreamSource(new StringReader(xml)));
        } catch (SAXException e) {
            if (errors.isEmpty()) errors.add(e.getMessage());
        } catch (IOException e) {
            errors.add("Lecture du document impossible : " + e.getMessage());
        }
        return new ValidationResult(errors.isEmpty(), errors);
    }

    /** Valide un objet JAXB : il est converti en XML puis contrôlé par le XSD (types et restrictions). */
    public List<String> validateObject(ScanReport report) {
        List<String> errors = new ArrayList<>();
        if (report == null) {
            errors.add("Le rapport est vide");
            return errors;
        }
        try {
            Marshaller m = context().createMarshaller();
            m.setSchema(schema());
            m.setEventHandler(event -> {
                errors.add(event.getMessage());
                return true; // continuer pour collecter toutes les erreurs
            });
            m.marshal(report, new StringWriter());
        } catch (JAXBException | SAXException e) {
            if (errors.isEmpty()) errors.add(String.valueOf(e.getMessage()));
        }
        return errors;
    }

    public ImportSummary importReport(ScanReport report) {
        List<String> errors = validateObject(report);
        if (!errors.isEmpty()) {
            throw new InvalidInputException("Rapport de scan invalide (" + errors.size() + " erreur(s))", errors);
        }
        LocalDate detected;
        try {
            detected = LocalDate.parse(report.getDate());
        } catch (DateTimeParseException e) {
            detected = LocalDate.now();
        }
        final LocalDate detectedAt = detected;
        final String scanner = report.getScanner();

        return Db.tx(em -> {
            ImportSummary s = new ImportSummary();
            for (Host host : report.getHosts()) {
                s.setHosts(s.getHosts() + 1);
                Asset asset = findAsset(em, host.getIp());
                boolean newAsset = asset == null;
                if (newAsset) {
                    asset = new Asset();
                    asset.setIp(host.getIp());
                    asset.setHostname(host.getHostname());
                    asset.setCriticality(Criticality.MEDIUM);
                    em.persist(asset);
                    s.setNewAssets(s.getNewAssets() + 1);
                }
                for (ScanFinding sf : host.getFindings()) {
                    Vulnerability vuln = findVulnerability(em, sf.getCve());
                    if (vuln == null) {
                        vuln = new Vulnerability();
                        vuln.setCveId(sf.getCve());
                        vuln.setTitle(sf.getCve() + " (importé depuis " + scanner + ")");
                        vuln.setCvss(sf.getCvss());
                        vuln.setSeverity(Severity.fromCvss(sf.getCvss()));
                        em.persist(vuln);
                        s.setNewVulnerabilities(s.getNewVulnerabilities() + 1);
                    }
                    boolean exists = !newAsset && em.createQuery(
                                    "select count(f) from Finding f where f.asset.id = :a and f.vulnerability.id = :v",
                                    Long.class)
                            .setParameter("a", asset.getId()).setParameter("v", vuln.getId())
                            .getSingleResult() > 0;
                    if (exists) {
                        s.setDuplicates(s.getDuplicates() + 1);
                        continue;
                    }
                    Finding f = new Finding();
                    f.setAsset(asset);
                    f.setVulnerability(vuln);
                    f.setStatus(FindingStatus.OPEN);
                    f.setPort(sf.getPort());
                    f.setDetectedAt(detectedAt);
                    em.persist(f);
                    s.setNewFindings(s.getNewFindings() + 1);
                }
            }
            return s;
        });
    }

    private static Asset findAsset(EntityManager em, String ip) {
        return em.createQuery("select a from Asset a where a.ip = :ip", Asset.class)
                .setParameter("ip", ip).getResultStream().findFirst().orElse(null);
    }

    private static Vulnerability findVulnerability(EntityManager em, String cve) {
        return em.createQuery("select v from Vulnerability v where v.cveId = :cve", Vulnerability.class)
                .setParameter("cve", cve).getResultStream().findFirst().orElse(null);
    }

    private static String format(SAXParseException e) {
        return "ligne " + e.getLineNumber() + ", colonne " + e.getColumnNumber() + " : " + e.getMessage();
    }
}
