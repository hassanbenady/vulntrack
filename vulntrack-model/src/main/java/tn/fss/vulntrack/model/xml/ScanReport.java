package tn.fss.vulntrack.model.xml;

import jakarta.xml.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Objet métier échangé avec le service SOAP et converti en XML par JAXB.
 * Correspond à l'élément racine &lt;scanReport&gt; du schéma xml/scan-report.xsd.
 */
@XmlRootElement(name = "scanReport")
@XmlAccessorType(XmlAccessType.FIELD)
public class ScanReport {

    @XmlAttribute(required = true)
    private String scanner;

    /** Date du scan au format ISO (yyyy-MM-dd). */
    @XmlAttribute(required = true)
    private String date;

    @XmlElement(name = "host")
    private List<Host> hosts = new ArrayList<>();

    public ScanReport() {
    }

    public String getScanner() { return scanner; }
    public void setScanner(String scanner) { this.scanner = scanner; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public List<Host> getHosts() { return hosts; }
    public void setHosts(List<Host> hosts) { this.hosts = hosts; }
}
