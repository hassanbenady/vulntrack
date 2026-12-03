package tn.fss.vulntrack.business;

/** Conflit avec l'état de la base : doublon, ressource encore référencée (REST : 409). */
public class DataConflictException extends BusinessException {
    public DataConflictException(String message) {
        super(message);
    }
}
