package tn.fss.vulntrack.soap;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import tn.fss.vulntrack.business.BusinessException;
import tn.fss.vulntrack.business.DataConflictException;
import tn.fss.vulntrack.business.InvalidInputException;
import tn.fss.vulntrack.business.ResourceNotFoundException;
import tn.fss.vulntrack.business.RiskService;
import tn.fss.vulntrack.business.ScanImportService;
import tn.fss.vulntrack.model.dto.AssetRisk;
import tn.fss.vulntrack.model.dto.ImportSummary;
import tn.fss.vulntrack.model.dto.ValidationResult;
import tn.fss.vulntrack.model.xml.ScanReport;

import java.util.List;

/**
 * Service SOAP d'ingestion des rapports de scan (échange formel machine à machine).
 * Cycle de vie : annotations JAX-WS -> publication (Endpoint.publish) -> WSDL/XSD -> proxy client -> tests SoapUI.
 * Les objets métier (ScanReport...) sont convertis en XML par JAXB.
 */
@WebService(serviceName = "ScanService", portName = "ScanServicePort",
        targetNamespace = "http://soap.vulntrack.fss.tn/")
public class ScanService {

    private final ScanImportService importer = new ScanImportService();
    private final RiskService risk = new RiskService();

    /** Importe un rapport : création des actifs, vulnérabilités et constats. */
    @WebMethod(operationName = "importScanReport")
    @WebResult(name = "summary")
    public ImportSummary importScanReport(@WebParam(name = "report") ScanReport report) throws VulnTrackFault {
        try {
            return importer.importReport(report);
        } catch (RuntimeException e) {
            throw toFault(e);
        }
    }

    /** Valide un document XML par rapport au XSD sans l'enregistrer. */
    @WebMethod(operationName = "validateReport")
    @WebResult(name = "result")
    public ValidationResult validateReport(@WebParam(name = "xml") String xml) {
        return importer.validateXml(xml);
    }

    /** Score de risque d'un actif identifié par son adresse IP. */
    @WebMethod(operationName = "getAssetRisk")
    @WebResult(name = "risk")
    public AssetRisk getAssetRisk(@WebParam(name = "ip") String ip) throws VulnTrackFault {
        try {
            return risk.byIp(ip);
        } catch (RuntimeException e) {
            throw toFault(e);
        }
    }

    /** Risque de tous les actifs, du plus risqué au moins risqué. */
    @WebMethod(operationName = "listAssetRisks")
    @WebResult(name = "risks")
    public List<AssetRisk> listAssetRisks() throws VulnTrackFault {
        try {
            return risk.all();
        } catch (RuntimeException e) {
            throw toFault(e);
        }
    }

    /** Convertit une erreur métier en SOAP Fault structuré. */
    private static VulnTrackFault toFault(RuntimeException e) {
        if (e instanceof InvalidInputException in) {
            return new VulnTrackFault(in.getMessage(), new FaultInfo("INVALID_INPUT", in.getMessage(), in.getViolations()), e);
        }
        if (e instanceof ResourceNotFoundException) {
            return new VulnTrackFault(e.getMessage(), new FaultInfo("NOT_FOUND", e.getMessage(), List.of()), e);
        }
        if (e instanceof DataConflictException) {
            return new VulnTrackFault(e.getMessage(), new FaultInfo("CONFLICT", e.getMessage(), List.of()), e);
        }
        if (e instanceof BusinessException) {
            return new VulnTrackFault(e.getMessage(), new FaultInfo("BUSINESS_ERROR", e.getMessage(), List.of()), e);
        }
        String msg = "Erreur interne du service (base de données indisponible ?)";
        return new VulnTrackFault(msg, new FaultInfo("INTERNAL_ERROR", msg, List.of(String.valueOf(e.getMessage()))), e);
    }
}
