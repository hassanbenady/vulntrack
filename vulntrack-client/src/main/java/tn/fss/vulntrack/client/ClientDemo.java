package tn.fss.vulntrack.client;

import tn.fss.vulntrack.client.soap.VulnTrackFault;

/**
 * Démonstration en console des deux clients (sans interface graphique) :
 * c'est le « client » du cycle de vie SOAP (proxy généré) et du client REST.
 * Lancement : mvn -pl vulntrack-client exec:java -Dexec.mainClass=tn.fss.vulntrack.client.ClientDemo
 */
public class ClientDemo {

    public static void main(String[] args) throws Exception {
        RestClient rest = new RestClient(System.getenv().getOrDefault("VULNTRACK_REST_URL", "http://localhost:8080/api"));
        SoapClient soap = new SoapClient(System.getenv().getOrDefault("VULNTRACK_SOAP_URL", "http://localhost:8081/vulntrack/scan"));

        System.out.println("== REST : statistiques");
        var stats = rest.stats();
        System.out.println("actifs=" + stats.getAssets() + " vulnérabilités=" + stats.getVulnerabilities()
                + " constats=" + stats.getFindings() + " à traiter=" + stats.getOpenFindings());
        System.out.println("par sévérité : " + stats.getBySeverity());

        System.out.println("== REST : erreur 404");
        try {
            rest.assets(null, null).stream().findFirst().ifPresent(a -> System.out.println("premier actif : " + a));
            new RestClient(rest.getBase()).deleteAsset(999999);
        } catch (ApiException e) {
            System.out.println("HTTP " + e.getStatus() + " : " + e.getMessage());
        }

        System.out.println("== SOAP : validateReport (document invalide)");
        var validation = soap.validate("<scanReport scanner=\"Foo\" date=\"2026-12-01\"><host ip=\"1.1.1.1\" hostname=\"x\"/></scanReport>");
        System.out.println("valide = " + validation.isValid());
        validation.getErrors().forEach(e -> System.out.println("  - " + e));

        System.out.println("== SOAP : getAssetRisk");
        var risk = soap.risk("192.168.1.10");
        System.out.println(risk.getHostname() + " score=" + risk.getRiskScore() + " niveau=" + risk.getLevel());

        System.out.println("== SOAP : Fault (adresse inconnue)");
        try {
            soap.risk("192.168.1.250");
        } catch (VulnTrackFault f) {
            System.out.println(SoapClient.describe(f));
        }

        System.out.println("== SOAP : importScanReport (JAXB : XML -> objets -> XML)");
        var summary = soap.importXml("""
                <scanReport scanner="Nessus" date="2026-12-02">
                  <host ip="192.168.1.10" hostname="web01"><finding cve="CVE-2024-3094" cvss="10.0" port="443"/></host>
                </scanReport>""");
        System.out.println("hôtes=" + summary.getHosts() + " nouveaux constats=" + summary.getNewFindings()
                + " doublons=" + summary.getDuplicates());
    }
}
