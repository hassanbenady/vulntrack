package tn.fss.vulntrack.model.xml;

import jakarta.xml.bind.annotation.*;

/** Vulnérabilité détectée sur un hôte (élément &lt;finding&gt;). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "finding")
public class ScanFinding {

    @XmlAttribute(required = true)
    private String cve;

    @XmlAttribute(required = true)
    private double cvss;

    @XmlAttribute(required = true)
    private int port;

    public ScanFinding() {
    }

    public ScanFinding(String cve, double cvss, int port) {
        this.cve = cve;
        this.cvss = cvss;
        this.port = port;
    }

    public String getCve() { return cve; }
    public void setCve(String cve) { this.cve = cve; }
    public double getCvss() { return cvss; }
    public void setCvss(double cvss) { this.cvss = cvss; }
    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }
}
