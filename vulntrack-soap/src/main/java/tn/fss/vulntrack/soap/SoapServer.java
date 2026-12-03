package tn.fss.vulntrack.soap;

import jakarta.xml.ws.Endpoint;
import tn.fss.vulntrack.business.Db;

/**
 * Publication du service SOAP (étape « publication » du cycle de vie).
 * Adresse par défaut : http://0.0.0.0:8081/vulntrack/scan  (variable VULNTRACK_SOAP_URL)
 * Le contrat WSDL est ensuite disponible sur  <adresse>?wsdl
 */
public class SoapServer {

    public static void main(String[] args) {
        String url = System.getenv().getOrDefault("VULNTRACK_SOAP_URL", "http://0.0.0.0:8081/vulntrack/scan");
        Endpoint endpoint = Endpoint.publish(url, new ScanService());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            endpoint.stop();
            Db.close();
        }));
        String shown = url.replace("0.0.0.0", "localhost");
        System.out.println("Service SOAP publié : " + shown);
        System.out.println("Contrat WSDL        : " + shown + "?wsdl");
        System.out.println("XSD généré          : " + shown + "?xsd=1");
    }
}
