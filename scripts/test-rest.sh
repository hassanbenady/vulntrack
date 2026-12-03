#!/usr/bin/env bash
# Test de bout en bout du service REST : CRUD complet + codes d'erreur (400, 404, 409).
# Prérequis : base MySQL initialisée et service REST démarré.
# Utilisation : scripts/test-rest.sh [URL_DE_BASE]     (défaut : http://localhost:8080/api)
BASE="${1:-http://localhost:8080/api}"
PASS=0; FAIL=0
CODE=""; BODY=""; LOCATION=""

# req METHOD CHEMIN [CORPS_JSON]  ->  remplit CODE, BODY, LOCATION
req() {
  local method="$1" path="$2" data="$3" out
  if [ -n "$data" ]; then
    out=$(curl -s -i -X "$method" -H 'Content-Type: application/json' -d "$data" "$BASE$path")
  else
    out=$(curl -s -i -X "$method" "$BASE$path")
  fi
  CODE=$(printf '%s' "$out" | head -n1 | awk '{print $2}')
  LOCATION=$(printf '%s' "$out" | grep -i '^location:' | tr -d '\r' | awk '{print $2}')
  BODY=$(printf '%s' "$out" | sed '1,/^\r\?$/d')
}

# expect CODE_ATTENDU DESCRIPTION
expect() {
  if [ "$CODE" = "$1" ]; then PASS=$((PASS+1)); printf '  \033[32mOK\033[0m   %s (%s)\n' "$2" "$CODE"
  else FAIL=$((FAIL+1)); printf '  \033[31mECHEC\033[0m %s : attendu %s, reçu %s\n        %s\n' "$2" "$1" "$CODE" "$BODY"; fi
}
id_of() { printf '%s' "$BODY" | grep -o '"id":[0-9]*' | head -n1 | cut -d: -f2; }
contains() {
  if printf '%s' "$BODY" | grep -q "$1"; then PASS=$((PASS+1)); printf '  \033[32mOK\033[0m   %s\n' "$2"
  else FAIL=$((FAIL+1)); printf '  \033[31mECHEC\033[0m %s : "%s" absent de %s\n' "$2" "$1" "$BODY"; fi
}

IP="10.$((RANDOM%250+1)).$((RANDOM%250+1)).$((RANDOM%250+1))"
CVE="CVE-2026-$((RANDOM%9000+1000))"

echo "== Actifs (assets)"
req GET /assets;                                                   expect 200 "GET /assets"
req GET "/assets?criticality=HIGH";                                expect 200 "GET /assets?criticality=HIGH (filtre)"
req GET "/assets?criticality=BANANE";                              expect 400 "filtre criticality inconnu"
req POST /assets "{\"hostname\":\"test-srv\",\"ip\":\"$IP\",\"os\":\"Debian 12\",\"criticality\":\"MEDIUM\",\"owner\":\"Test\"}"
expect 201 "POST /assets (création)"; ASSET=$(id_of)
[ -n "$LOCATION" ] && echo "        Location: $LOCATION"
req POST /assets "{\"hostname\":\"autre\",\"ip\":\"$IP\",\"criticality\":\"LOW\"}";  expect 409 "POST /assets IP en double"
req POST /assets '{"hostname":"x","ip":"999.1.1.1","criticality":"LOW"}';            expect 400 "POST /assets IP invalide"
req POST /assets '{"ip":"10.9.9.9"}';                                                expect 400 "POST /assets champs obligatoires manquants"
req POST /assets '{"hostname": "x", "ip": ';                                         expect 400 "POST /assets JSON mal formé"
req POST /assets '{"hostname":"x","ip":"10.9.9.9","criticality":"ENORME"}';          expect 400 "POST /assets énumération inconnue"
req GET "/assets/$ASSET";                                          expect 200 "GET /assets/{id}"
req GET /assets/999999;                                            expect 404 "GET /assets/999999 (absent)"
req PUT "/assets/$ASSET" "{\"hostname\":\"test-srv-2\",\"ip\":\"$IP\",\"os\":\"Debian 12\",\"criticality\":\"HIGH\",\"owner\":\"Test\"}"
expect 200 "PUT /assets/{id}"; contains '"hostname":"test-srv-2"' "  -> valeur modifiée"
req PUT "/assets/$ASSET" '{"hostname":"","ip":"10.0.0.1","criticality":"LOW"}';     expect 400 "PUT /assets/{id} hostname vide"
req PUT /assets/999999 "{\"hostname\":\"z\",\"ip\":\"10.8.8.8\",\"criticality\":\"LOW\"}"; expect 404 "PUT /assets/999999 (absent)"

echo "== Vulnérabilités"
req GET /vulnerabilities;                                          expect 200 "GET /vulnerabilities"
req GET "/vulnerabilities?severity=CRITICAL";                      expect 200 "GET /vulnerabilities?severity=CRITICAL"
req POST /vulnerabilities "{\"cveId\":\"$CVE\",\"title\":\"Faille de test\",\"description\":\"demo\",\"cvss\":6.5}"
expect 201 "POST /vulnerabilities"; VULN=$(id_of); contains '"severity":"MEDIUM"' "  -> sévérité déduite du CVSS (6.5 = MEDIUM)"
req POST /vulnerabilities "{\"cveId\":\"$CVE\",\"title\":\"Doublon\",\"cvss\":5.0}";  expect 409 "POST /vulnerabilities CVE en double"
req POST /vulnerabilities '{"cveId":"CVE-24-1","title":"x","cvss":5.0}';              expect 400 "POST /vulnerabilities CVE mal formé"
req POST /vulnerabilities '{"cveId":"CVE-2026-9999","title":"x","cvss":11.5}';        expect 400 "POST /vulnerabilities CVSS hors plage"
req PUT "/vulnerabilities/$VULN" "{\"cveId\":\"$CVE\",\"title\":\"Faille de test (maj)\",\"cvss\":9.1}"
expect 200 "PUT /vulnerabilities/{id}"; contains '"severity":"CRITICAL"' "  -> sévérité recalculée (9.1 = CRITICAL)"
req GET /vulnerabilities/999999;                                   expect 404 "GET /vulnerabilities/999999 (absent)"
req DELETE /vulnerabilities/1;                                     expect 409 "DELETE vulnérabilité référencée par des constats"

echo "== Constats (findings)"
req POST /findings "{\"assetId\":$ASSET,\"vulnerabilityId\":$VULN,\"port\":8443}"
expect 201 "POST /findings"; FIND=$(id_of); contains '"status":"OPEN"' "  -> statut initial OPEN"
req POST /findings "{\"assetId\":$ASSET,\"vulnerabilityId\":$VULN}";   expect 409 "POST /findings couple actif/vulnérabilité en double"
req POST /findings "{\"assetId\":999999,\"vulnerabilityId\":$VULN}";   expect 400 "POST /findings actif inconnu"
req POST /findings "{\"assetId\":$ASSET,\"vulnerabilityId\":$VULN,\"port\":70000}"; expect 400 "POST /findings port invalide"
req GET "/findings?assetId=$ASSET";                                expect 200 "GET /findings?assetId="
req GET "/assets/$ASSET/findings";                                 expect 200 "GET /assets/{id}/findings (sous-ressource)"
req PATCH "/findings/$FIND/status" '{"status":"IN_PROGRESS"}';     expect 200 "PATCH /findings/{id}/status"
req PATCH "/findings/$FIND/status" '{"status":"TERMINE"}';         expect 400 "PATCH statut inconnu"
req GET /findings/999999;                                          expect 404 "GET /findings/999999 (absent)"

echo "== Tickets"
req POST /tickets "{\"findingId\":$FIND,\"assignee\":\"alice\",\"dueDate\":\"2099-01-31\",\"comment\":\"Appliquer le correctif\"}"
expect 201 "POST /tickets"; TICKET=$(id_of)
req POST /tickets "{\"findingId\":$FIND,\"assignee\":\"alice\",\"dueDate\":\"2001-01-01\"}";  expect 400 "POST /tickets échéance dans le passé"
req POST /tickets "{\"findingId\":999999,\"assignee\":\"alice\",\"dueDate\":\"2099-01-31\"}";  expect 400 "POST /tickets constat inconnu"
req PUT "/tickets/$TICKET" "{\"assignee\":\"alice\",\"dueDate\":\"2099-01-31\",\"closed\":true}"
expect 200 "PUT /tickets/{id} (clôture)"; contains '"closed":true' "  -> ticket clôturé"
req GET "/tickets?findingId=$FIND";                                expect 200 "GET /tickets?findingId="

echo "== Cohérence à la suppression"
req DELETE "/assets/$ASSET";                                       expect 409 "DELETE actif ayant un constat ouvert"
req PATCH "/findings/$FIND/status" '{"status":"FIXED"}';           expect 200 "PATCH constat -> FIXED"; contains '"fixedAt"' "  -> date de correction renseignée"

echo "== Statistiques et erreurs génériques"
req GET /stats/summary;                                            expect 200 "GET /stats/summary"
req GET /stats/risks;                                              expect 200 "GET /stats/risks"
req GET /route-inconnue;                                           expect 404 "GET route inconnue"
req PATCH /assets/1 '{}';                                          expect 405 "verbe non autorisé"

echo "== Nettoyage (DELETE)"
req DELETE "/tickets/$TICKET";                                     expect 204 "DELETE /tickets/{id}"
req DELETE "/tickets/$TICKET";                                     expect 404 "DELETE ticket déjà supprimé"
req DELETE "/findings/$FIND";                                      expect 204 "DELETE /findings/{id}"
req DELETE "/vulnerabilities/$VULN";                               expect 204 "DELETE /vulnerabilities/{id}"
req DELETE "/assets/$ASSET";                                       expect 204 "DELETE /assets/{id}"
req GET "/assets/$ASSET";                                          expect 404 "GET actif supprimé"

echo
echo "Résultat : $PASS réussis, $FAIL échecs"
[ "$FAIL" -eq 0 ]
