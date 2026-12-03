package tn.fss.vulntrack.client;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import jakarta.xml.ws.BindingProvider;
import tn.fss.vulntrack.client.soap.AssetRisk;
import tn.fss.vulntrack.client.soap.ImportSummary;
import tn.fss.vulntrack.client.soap.ScanReport;
import tn.fss.vulntrack.client.soap.ScanService;
import tn.fss.vulntrack.client.soap.ScanService_Service;
import tn.fss.vulntrack.client.soap.ValidationResult;
import tn.fss.vulntrack.client.soap.VulnTrackFault;

import javax.xml.transform.stream.StreamSource;
import java.io.StringReader;
import java.net.URL;
import java.util.List;

/**
 * Client du service SOAP via le PROXY généré par wsimport à partir du contrat WSDL
 * (src/main/resources/wsdl/ScanService.wsdl). Le document XML est converti en objets
 * (ScanReport, Host, Finding) par JAXB avant l'appel distant.
 */
public class SoapClient {

    private final ScanService port;
    private final String endpoint;

    public SoapClient(String endpoint) {
        this.endpoint = endpoint;
        URL wsdl = SoapClient.class.getResource("/wsdl/ScanService.wsdl");
        this.port = new ScanService_Service(wsdl).getScanServicePort();
        BindingProvider provider = (BindingProvider) port;
        provider.getRequestContext().put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, endpoint);
        provider.getRequestContext().put("com.sun.xml.ws.connect.timeout", 5000);
        provider.getRequestContext().put("com.sun.xml.ws.request.timeout", 20000);
    }

    public String getEndpoint() {
        return endpoint;
    }

    /** Opération validateReport : contrôle du XML par le XSD côté serveur. */
    public ValidationResult validate(String xml) {
        return port.validateReport(xml);
    }

    /** Convertit le XML en objets JAXB puis appelle importScanReport. */
    public ImportSummary importXml(String xml) throws VulnTrackFault, JAXBException {
        return port.importScanReport(parse(xml));
    }

    public AssetRisk risk(String ip) throws VulnTrackFault {
        return port.getAssetRisk(ip);
    }

    public List<AssetRisk> risks() throws VulnTrackFault {
        return port.listAssetRisks();
    }

    /** Désérialisation JAXB : XML -> objet métier ScanReport. */
    static ScanReport parse(String xml) throws JAXBException {
        Unmarshaller u = JAXBContext.newInstance(ScanReport.class).createUnmarshaller();
        return u.unmarshal(new StreamSource(new StringReader(xml)), ScanReport.class).getValue();
    }

    /** Texte lisible d'un SOAP Fault (code, message et détails). */
    public static String describe(VulnTrackFault f) {
        StringBuilder sb = new StringBuilder("SOAP Fault");
        if (f.getFaultInfo() != null) {
            sb.append(" [").append(f.getFaultInfo().getCode()).append("]");
        }
        sb.append(" : ").append(f.getMessage());
        if (f.getFaultInfo() != null) {
            for (String d : f.getFaultInfo().getDetails()) {
                sb.append("\n  - ").append(d);
            }
        }
        return sb.toString();
    }
}
