package tn.fss.vulntrack.business;

import java.util.List;

/** Données invalides (REST : 400, SOAP : Fault INVALID_INPUT). */
public class InvalidInputException extends BusinessException {
    private final List<String> violations;

    public InvalidInputException(String message) {
        super(message);
        this.violations = List.of(message);
    }

    public InvalidInputException(String message, List<String> violations) {
        super(message);
        this.violations = List.copyOf(violations);
    }

    public List<String> getViolations() {
        return violations;
    }
}
