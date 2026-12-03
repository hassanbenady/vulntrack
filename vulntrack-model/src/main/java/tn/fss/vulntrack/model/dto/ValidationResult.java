package tn.fss.vulntrack.model.dto;

import java.util.ArrayList;
import java.util.List;

/** Résultat de la validation d'un rapport XML par rapport au XSD (opération SOAP validateReport). */
public class ValidationResult {
    private boolean valid;
    private List<String> errors = new ArrayList<>();

    public ValidationResult() {
    }

    public ValidationResult(boolean valid, List<String> errors) {
        this.valid = valid;
        this.errors = errors;
    }

    public boolean isValid() { return valid; }
    public void setValid(boolean valid) { this.valid = valid; }
    public List<String> getErrors() { return errors; }
    public void setErrors(List<String> errors) { this.errors = errors; }
}
