package tn.fss.vulntrack.business;

/** Ressource absente (REST : 404, SOAP : Fault NOT_FOUND). */
public class ResourceNotFoundException extends BusinessException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
