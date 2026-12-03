package tn.fss.vulntrack.model.xml;

import jakarta.xml.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/** Hôte analysé dans un rapport de scan. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "host")
public class Host {

    @XmlAttribute(required = true)
    private String ip;

    @XmlAttribute(required = true)
    private String hostname;

    @XmlElement(name = "finding")
    private List<ScanFinding> findings = new ArrayList<>();

    public Host() {
    }

    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getHostname() { return hostname; }
    public void setHostname(String hostname) { this.hostname = hostname; }
    public List<ScanFinding> getFindings() { return findings; }
    public void setFindings(List<ScanFinding> findings) { this.findings = findings; }
}
