# VulnTrack : plateforme orientée services de gestion des vulnérabilités

Mini-projet **Architecture SOA et services web** (LSI3, Faculté des Sciences de Sfax, 2026-2027).
Technologies : **XML / XSD / XPath (JAXP)**, **SOAP (Jakarta XML Web Services + JAXB)**, **REST (JAX-RS / Jersey) + MySQL (JPA/Hibernate)**, interface **JavaFX**.

VulnTrack centralise les résultats des scanners de vulnérabilités (OpenVAS, Nessus...) :
- un service **SOAP** reçoit les rapports de scan XML, les valide par un **XSD** strict et les importe (contrat formel machine à machine) ;
- un service **REST** gère les actifs, vulnérabilités, constats et tickets de correction (CRUD, JSON, base MySQL) ;
- une interface **JavaFX** consomme les deux services et affiche résultats et erreurs (y compris les SOAP Faults) ;
- un **score de risque** par actif = somme des CVSS des constats actifs x poids de criticité (LOW 1.0, MEDIUM 1.5, HIGH 2.0).

L'outil est **purement défensif** : il stocke et analyse des résultats, il ne scanne ni n'attaque aucun système.

> Cahier des charges : [docs/cahier-des-charges.md](docs/cahier-des-charges.md) · Rapport : [docs/rapport.md](docs/rapport.md) ·
> Script vidéo : [docs/video-script.md](docs/video-script.md) · Fiche de feedback : [docs/fiche-feedback.md](docs/fiche-feedback.md)

---

## 1. Architecture

```mermaid
flowchart LR
    S["Scanner / script externe"] -- "SOAP (XML) + WSDL" --> SOAP
    GUI["Client JavaFX"] -- "SOAP (proxy généré)" --> SOAP
    GUI -- "REST (JSON)" --> REST
    P["Postman / curl"] -- "REST (JSON)" --> REST
    subgraph Serveur
      SOAP["Service SOAP<br/>JAX-WS + JAXB"] --> BIZ["Couche métier<br/>validation, risque, import"]
      REST["Service REST<br/>Jersey (JAX-RS)"] --> BIZ
      BIZ --> JPA["JPA / Hibernate"]
    end
    JPA --> DB[("MySQL")]
```

| Module Maven | Rôle |
|---|---|
| `vulntrack-model` | entités JPA (`Asset`, `Vulnerability`, `Finding`, `Ticket`), classes JAXB (`ScanReport`, `Host`, `ScanFinding`), DTO |
| `vulntrack-business` | règles métier : validation, XSD, import des rapports, score de risque, accès JPA |
| `vulntrack-soap` | service SOAP `ScanService` (`@WebService`) + publication |
| `vulntrack-rest` | service REST (Jersey), livré en **war** (Tomcat 10) ou en mode autonome |
| `vulntrack-client` | interface JavaFX, client REST, **proxy SOAP généré par wsimport** à partir du WSDL |
| `xml-demo` | démonstration XML / XSD / XPath avec JAXP |

## 2. Prérequis

- **Java 17 ou plus** (développé et testé avec Java 21) et **Maven 3.9+**
- **MySQL 8** (ou Docker pour en lancer un en une commande)
- Optionnels : Tomcat 10.1, SoapUI, Postman

## 3. Installation

### 3.1 Base de données

Option A : avec Docker (MySQL 8, script exécuté automatiquement)

```bash
docker compose up -d
```

Option B : MySQL installé localement (crée la base `vulntrack`, l'utilisateur `vulntrack` / `vulntrack` et le jeu de test)

```bash
mysql -u root -p < database/schema.sql
```

Le script [database/schema.sql](database/schema.sql) crée les 4 tables avec leurs contraintes et insère 7 actifs, 24 vulnérabilités, 20 constats et 4 tickets.

Configuration de la connexion (valeurs par défaut entre parenthèses) : variables d'environnement
`VULNTRACK_DB_URL` (`jdbc:mysql://localhost:3306/vulntrack?...`), `VULNTRACK_DB_USER` (`vulntrack`), `VULNTRACK_DB_PASSWORD` (`vulntrack`).

### 3.2 Compilation

```bash
mvn clean install -DskipTests
```

## 4. Lancement

Ouvrir trois terminaux à la racine du dépôt.

**Service SOAP** (port 8081) :

```bash
mvn -pl vulntrack-soap exec:exec
```

Contrat WSDL : <http://localhost:8081/vulntrack/scan?wsdl> - XSD généré : <http://localhost:8081/vulntrack/scan?xsd=1>

**Service REST** (port 8080), au choix :

```bash
mvn -pl vulntrack-rest exec:exec
```

URL de base : <http://localhost:8080/api> (exemple : <http://localhost:8080/api/assets>)

ou **sous Tomcat 10** : copier `vulntrack-rest/target/vulntrack-rest.war` dans le dossier `webapps` de Tomcat ; l'URL de base devient
`http://localhost:8080/vulntrack-rest/api` (à indiquer au client avec `VULNTRACK_REST_URL`).

**Interface JavaFX** :

```bash
mvn -pl vulntrack-client javafx:run
```

Adresses par défaut : REST `http://localhost:8080/api` (`VULNTRACK_REST_URL`), SOAP `http://localhost:8081/vulntrack/scan` (`VULNTRACK_SOAP_URL`).

### Démonstrations en ligne de commande

```bash
mvn -pl xml-demo exec:exec          # XML bien formé, validation XSD, requêtes XPath
scripts/run-client-demo.sh          # clients REST et SOAP (proxy généré) en console
```

## 5. Tests

| Test | Commande / fichier | Ce qui est vérifié |
|---|---|---|
| REST de bout en bout | `scripts/test-rest.sh [url]` | CRUD complet, 55 contrôles : 200/201/204, 400, 404, 405, 409 |
| REST (Postman) | `postman/VulnTrack.postman_collection.json` | mêmes scénarios, avec scripts de test |
| SOAP (SoapUI) | importer le WSDL, requêtes prêtes dans `soapui/` | opérations, SOAP Fault `INVALID_INPUT` et `NOT_FOUND` |
| XML / XSD / XPath | `mvn -pl xml-demo exec:exec` | document valide, invalide (10 violations), 9 requêtes XPath |
| Clients | `scripts/run-client-demo.sh` | proxy SOAP généré, JAXB, client REST, erreurs |

Les résultats obtenus lors de la réalisation sont archivés dans [docs/tests](docs/tests) et les captures de l'interface dans [docs/captures](docs/captures).

## 6. Service REST

| Verbe | URI | Rôle | Codes |
|---|---|---|---|
| GET | `/assets` (`?criticality=`, `?q=`) | lister | 200, 400 |
| POST | `/assets` | créer | 201 + `Location`, 400, 409 |
| GET / PUT / DELETE | `/assets/{id}` | lire / modifier / supprimer | 200 / 200, 400, 404, 409 / 204, 404, 409 |
| GET | `/assets/{id}/findings` | constats d'un actif | 200, 404 |
| CRUD | `/vulnerabilities` (`?severity=`, `?q=`) | catalogue CVE | idem ; la sévérité est calculée depuis le CVSS |
| CRUD | `/findings` (`?assetId=`, `?status=`) | constats | idem |
| PATCH | `/findings/{id}/status` | changer le statut | 200, 400, 404 |
| CRUD | `/tickets` (`?findingId=`, `?closed=`) | tickets de correction | idem |
| GET | `/stats/summary`, `/stats/risks` | tableau de bord, risques | 200 |

Format d'erreur uniforme : `{"status":400,"error":"Bad Request","message":"...","details":["..."]}`.

## 7. Service SOAP (`ScanService`)

| Opération | Entrée | Sortie | Fault |
|---|---|---|---|
| `importScanReport` | `ScanReport` (objet JAXB) | `ImportSummary` | `INVALID_INPUT` (violations du XSD) |
| `validateReport` | texte XML | `ValidationResult` | - |
| `getAssetRisk` | adresse IP | `AssetRisk` | `INVALID_INPUT`, `NOT_FOUND` |
| `listAssetRisks` | - | liste d'`AssetRisk` | - |

Le contrat est conservé dans [docs/contrat](docs/contrat) ; le client en génère le proxy au build (`jaxws-maven-plugin`, goal `wsimport`).

## 8. Arborescence

```
vulntrack/
├── database/schema.sql          script de création + jeu de test
├── xml/                         scan-report.xsd, scan-report.xml (valide), scan-report-invalid.xml
├── vulntrack-model/ -business/ -soap/ -rest/ -client/   modules Maven
├── xml-demo/                    démo JAXP
├── soapui/                      requêtes SOAP prêtes à l'emploi
├── postman/                     collection Postman
├── scripts/                     test-rest.sh, run-client-demo.sh
├── docs/                        cahier des charges, rapport, vidéo, feedback, tests, captures, contrat
├── docker-compose.yml           MySQL en une commande
└── pom.xml                      POM parent
```

## 9. Dépannage

- **`Communications link failure` / service injoignable** : MySQL n'est pas démarré ou `VULNTRACK_DB_URL` est incorrect.
- **`Access denied for user 'vulntrack'`** : le script `schema.sql` n'a pas été exécuté (il crée l'utilisateur).
- **Port 8080 déjà utilisé** : ne lancer qu'un seul service REST (autonome *ou* Tomcat), ou changer `VULNTRACK_REST_URL` côté serveur autonome (`http://0.0.0.0:9090/api/`) et côté client.
- **JavaFX ne démarre pas** : vérifier Java 17+ ; lancer avec `mvn -pl vulntrack-client javafx:run` (et non en double-cliquant sur le jar).

## 10. À compléter avant le rendu

- [ ] noms de l'équipe dans le cahier des charges et le rapport ;
- [ ] captures **SoapUI** et **Postman** à insérer dans le rapport (les requêtes sont prêtes) ;
- [ ] enregistrer la vidéo ([script](docs/video-script.md)) et ajouter son lien ;
- [ ] remplir les fiches de feedback des autres équipes ([modèle](docs/fiche-feedback.md)) ;
- [ ] pousser le dépôt sur GitHub (le dossier `target/` est déjà ignoré par `.gitignore`).
