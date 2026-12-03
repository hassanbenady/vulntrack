package tn.fss.vulntrack.business;

import tn.fss.vulntrack.model.Asset;
import tn.fss.vulntrack.model.Vulnerability;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Règles de validation des entrées (cohérence des données avant la base). */
final class Validators {

    static final Pattern IPV4 = Pattern.compile(
            "((25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)");
    static final Pattern CVE = Pattern.compile("CVE-\\d{4}-\\d{4,}");

    private Validators() {
    }

    static void asset(Asset a) {
        List<String> errors = new ArrayList<>();
        if (a == null) {
            throw new InvalidInputException("Corps de requête manquant");
        }
        if (isBlank(a.getHostname())) errors.add("hostname est obligatoire");
        else if (a.getHostname().length() > 100) errors.add("hostname : 100 caractères maximum");
        if (isBlank(a.getIp())) errors.add("ip est obligatoire");
        else if (!IPV4.matcher(a.getIp()).matches()) errors.add("ip doit être une adresse IPv4 valide");
        if (a.getCriticality() == null) errors.add("criticality est obligatoire (LOW, MEDIUM ou HIGH)");
        if (a.getOs() != null && a.getOs().length() > 100) errors.add("os : 100 caractères maximum");
        if (a.getOwner() != null && a.getOwner().length() > 100) errors.add("owner : 100 caractères maximum");
        throwIfAny(errors);
    }

    static void vulnerability(Vulnerability v) {
        List<String> errors = new ArrayList<>();
        if (v == null) {
            throw new InvalidInputException("Corps de requête manquant");
        }
        if (isBlank(v.getCveId())) errors.add("cveId est obligatoire");
        else if (!CVE.matcher(v.getCveId()).matches()) errors.add("cveId doit respecter le format CVE-AAAA-NNNN");
        if (isBlank(v.getTitle())) errors.add("title est obligatoire");
        else if (v.getTitle().length() > 200) errors.add("title : 200 caractères maximum");
        if (v.getCvss() == null) errors.add("cvss est obligatoire");
        else if (v.getCvss() < 0.0 || v.getCvss() > 10.0) errors.add("cvss doit être compris entre 0.0 et 10.0");
        throwIfAny(errors);
    }

    static void port(Integer port, List<String> errors) {
        if (port != null && (port < 1 || port > 65535)) {
            errors.add("port doit être compris entre 1 et 65535");
        }
    }

    static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    static void throwIfAny(List<String> errors) {
        if (!errors.isEmpty()) {
            throw new InvalidInputException("Données invalides : " + String.join(" ; ", errors), errors);
        }
    }

    /** Convertit un paramètre de filtre en énumération (null si absent, 400 si inconnu). */
    static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String field) {
        if (isBlank(value)) {
            return null;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidInputException("Valeur inconnue pour " + field + " : " + value);
        }
    }
}
