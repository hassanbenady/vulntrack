package tn.fss.vulntrack.business;

/** Erreur métier : la couche service la convertit en code HTTP (REST) ou en SOAP Fault (SOAP). */
public abstract class BusinessException extends RuntimeException {
    protected BusinessException(String message) {
        super(message);
    }
}
