package tn.fss.vulntrack.soap;

import jakarta.xml.ws.WebFault;

/**
 * Exception métier exposée comme SOAP Fault.
 * Codes : INVALID_INPUT (données invalides), NOT_FOUND, CONFLICT, INTERNAL_ERROR.
 */
@WebFault(name = "VulnTrackFault", targetNamespace = "http://soap.vulntrack.fss.tn/")
public class VulnTrackFault extends Exception {

    private final FaultInfo faultInfo;

    public VulnTrackFault(String message, FaultInfo faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public VulnTrackFault(String message, FaultInfo faultInfo, Throwable cause) {
        super(message, cause);
        this.faultInfo = faultInfo;
    }

    public FaultInfo getFaultInfo() {
        return faultInfo;
    }
}
