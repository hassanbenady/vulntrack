# Rapport de mini-projet : VulnTrack

**Matière :** Architecture SOA et services web, LSI3, Faculté des Sciences de Sfax, 2026-2027
**Équipe :** *(à compléter : noms et prénoms)*
**Dépôt GitHub :** *(à compléter : lien)* · **Vidéo :** *(à compléter : lien)*

> Ce rapport est écrit en Markdown. Pour le rendre en PDF : l'ouvrir dans VS Code (extension « Markdown PDF »), ou `pandoc rapport.md -o rapport.pdf`, ou le coller dans Word. Les images sont dans `docs/captures` et les résultats de tests dans `docs/tests`.

---

## 1. Présentation du sujet (critère B5)

### 1.1 Problème traité
Une organisation possède de nombreux actifs informatiques (serveurs, postes, équipements réseau). Des scanners de vulnérabilités (OpenVAS, Nessus...) produisent régulièrement des rapports, souvent en XML, qui listent les failles détectées (identifiant **CVE**, score **CVSS**). Sans outil central, ces rapports restent dispersés : on ne sait pas quelles failles sont critiques, qui les traite, ni si elles sont corrigées.

### 1.2 Solution : VulnTrack
VulnTrack est une application **orientée services** qui centralise ces informations :
- un service **SOAP** reçoit les rapports de scan XML, les valide par un **XSD** strict (types et restrictions) et les importe ;
- un service **REST** gère les actifs, vulnérabilités, constats et tickets de correction dans une base **MySQL** ;
- une interface **JavaFX** consomme les deux services ;
- un **score de risque** classe les actifs : `risque(actif) = Σ (CVSS du constat actif × poids de criticité)`, avec les poids LOW = 1.0, MEDIUM = 1.5, HIGH = 2.0, et les niveaux LOW (< 10), MEDIUM (< 30), HIGH (< 60), CRITICAL (≥ 60).

### 1.3 Utilisateurs

| Acteur | Besoin |
|---|---|
| Analyste sécurité | importer les rapports, trier les failles |
| Administrateur système / développeur | recevoir et clôturer les tickets de correction |
| Responsable | tableau de bord, actifs les plus risqués |
| Scanner / script externe | contrat WSDL stable et erreurs explicites (client machine) |

### 1.4 Ce qui distingue le sujet
- Domaine réel (cybersécurité) et normes réelles (CVE, CVSS), loin des exemples du cours (calculatrice).
- Intégration par **rapports XML validés par un XSD** : cas d'usage naturel du couple XML/SOAP.
- Logique métier propre : déduction de la sévérité depuis le CVSS, score de risque, gestion des doublons à l'import, cohérence des suppressions.
- L'outil est **purement défensif** : il ne scanne rien, il stocke et analyse.

---

## 2. Architecture (critère A2)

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

### 2.1 Séparation des couches

| Couche | Module | Responsabilité |
|---|---|---|
| **Modèle** | `vulntrack-model` | entités JPA (`Asset`, `Vulnerability`, `Finding`, `Ticket`), classes JAXB (`ScanReport`, `Host`, `ScanFinding`), DTO |
| **Métier** | `vulntrack-business` | validation des données, validation XSD, import des rapports, score de risque, transactions JPA |
| **Service** | `vulntrack-soap`, `vulntrack-rest` | exposition SOAP et REST, **sans logique métier** : conversion des erreurs métier en SOAP Fault ou en code HTTP |
| **Client** | `vulntrack-client` | interface JavaFX, proxy SOAP, client REST |

Les deux services appellent **la même couche métier** : une règle (par exemple « un CVE est unique », « la sévérité découle du CVSS ») est écrite une seule fois et reste cohérente quel que soit le protocole.

### 2.2 Répartition en services et justification SOAP / REST

| Service | Style | Pourquoi |
|---|---|---|
| **Ingestion des rapports de scan** | **SOAP** | échange formel **machine à machine** ; contrat strict (WSDL + XSD) ; typage fort ; erreurs structurées (SOAP Fault avec code et détails) ; les outils de sécurité d'entreprise parlent XML |
| **Gestion des actifs, vulnérabilités, constats, tickets** | **REST** | opérations CRUD sur des **ressources** ; JSON léger ; verbes HTTP et codes de statut standards ; simple à consommer depuis une interface ou un script |

### 2.3 Interopérabilité
- Le service SOAP publie un **WSDL** : n'importe quel langage (Java, Python, .NET...) peut générer son client.
- Le service REST n'impose que HTTP et JSON : testable avec `curl`, Postman, un navigateur.
- Les échanges ne dépendent ni de la plateforme ni du langage du client (contrairement à RMI).

---

## 3. Choix technologiques

| Besoin | Choix | Justification |
|---|---|---|
| Langage, build | Java 17+, Maven (multi-modules) | recommandés par le cours ; modules = séparation des couches |
| XML | JAXP (DOM, `SchemaFactory`, XPath) | API standard du JDK, sans dépendance |
| SOAP | Jakarta XML Web Services (implémentation Metro `jaxws-rt` 4.0) + JAXB 4 | annotations `@WebService`, génération automatique du WSDL ; JAXB convertit objets ↔ XML |
| REST | JAX-RS avec **Jersey 3.1**, déployé sur **Tomcat 10** (war) ou en mode autonome | norme Jakarta REST ; Tomcat 10 = espace de noms `jakarta.*` |
| JSON | Jackson (avec module `jsr310` pour les dates) | intégré à Jersey |
| Base de données | **MySQL 8** avec **JPA / Hibernate 6** | base relationnelle adaptée : entités liées (actif ↔ constat ↔ vulnérabilité), contraintes d'unicité et de clés étrangères ; JPA évite le SQL à la main et protège de l'injection SQL (requêtes paramétrées) |
| Interface | **JavaFX 21** | application de bureau ; consomme directement le proxy SOAP généré (Java) et le client REST |
| Tests | `curl` / script shell, Postman, SoapUI | outils vus en TP |

Pourquoi **MySQL** et pas NoSQL : les données sont fortement relationnelles et les règles de cohérence (unicité du couple actif/vulnérabilité, impossibilité de supprimer un actif avec constats ouverts) s'expriment naturellement par des contraintes relationnelles.

---

## 4. XML, XSD, XPath (critère A1)

Fichiers : [`xml/scan-report.xml`](../xml/scan-report.xml) (valide), [`xml/scan-report-invalid.xml`](../xml/scan-report-invalid.xml) (invalide), [`xml/scan-report.xsd`](../xml/scan-report.xsd). Programme : `xml-demo/.../XmlDemo.java` (JAXP). Sortie complète : [`tests/xml-demo-output.txt`](tests/xml-demo-output.txt).

### 4.1 Document XML
```xml
<scanReport scanner="OpenVAS" date="2026-12-01">
  <host ip="192.168.1.10" hostname="web01">
    <finding cve="CVE-2024-3094" cvss="10.0" port="443"/>
    <finding cve="CVE-2023-4863" cvss="8.8" port="80"/>
  </host>
  ...
</scanReport>
```

### 4.2 Schéma XSD : contraintes sur les valeurs

| Champ | Contrainte XSD |
|---|---|
| `cve` | `xs:pattern` `CVE-\d{4}-\d{4,}` |
| `cvss` | `xs:decimal`, `minInclusive 0.0`, `maxInclusive 10.0` |
| `ip` | motif IPv4 (chaque octet de 0 à 255) |
| `port` | `xs:int` de 1 à 65535 |
| `scanner` | énumération : OpenVAS, Nessus, Nmap, Autre |
| `date` | `xs:date` |
| unicité | `xs:unique` : une IP par rapport, un CVE par hôte |

### 4.3 Validation : résultat
- `scan-report.xml` : **conforme**.
- `scan-report-invalid.xml` : **10 erreurs** détectées (scanner inconnu, IP `999.1.1.1`, CVE `CVE-24-1`, CVSS `11.5`, port `70000`), chacune avec sa ligne.

### 4.4 Requêtes XPath

| Question | Requête | Résultat |
|---|---|---|
| nombre de constats | `count(//finding)` | 6 |
| CVSS moyen | `sum(//finding/@cvss) div count(//finding)` | 8.55 |
| CVE critiques | `//finding[@cvss >= 9]/@cve` | CVE-2024-3094, CVE-2021-44228 |
| CVE d'une machine | `//host[@ip='192.168.1.10']/finding/@cve` | 3 CVE |
| machines avec CVSS > 7 | `//host[finding[@cvss > 7]]/@hostname` | web01, db01, print-server |
| machines sans constat | `//host[not(finding)]/@hostname` | test-vm |
| machines exposant SSH | `//finding[@port=22]/../@hostname` | db01 |

### 4.5 Sécurité du traitement XML
Le validateur côté serveur désactive l'accès aux DTD et schémas externes (`ACCESS_EXTERNAL_DTD`, `ACCESS_EXTERNAL_SCHEMA`) pour empêcher les attaques **XXE**.

---

## 5. Service SOAP : cycle de vie (critère A3)

Classe : `vulntrack-soap/.../ScanService.java`. Contrat : [`contrat/ScanService.wsdl`](contrat/ScanService.wsdl) et [`contrat/ScanService_schema1.xsd`](contrat/ScanService_schema1.xsd).

### Étape 1 : exposition par annotations
```java
@WebService(serviceName = "ScanService", portName = "ScanServicePort", targetNamespace = "http://soap.vulntrack.fss.tn/")
public class ScanService {
    @WebMethod(operationName = "importScanReport") @WebResult(name = "summary")
    public ImportSummary importScanReport(@WebParam(name = "report") ScanReport report) throws VulnTrackFault { ... }
    // validateReport, getAssetRisk, listAssetRisks
}
```

### Étape 2 : publication
`SoapServer` appelle `Endpoint.publish("http://0.0.0.0:8081/vulntrack/scan", new ScanService())`.

### Étape 3 : consultation du contrat
`http://localhost:8081/vulntrack/scan?wsdl` et `?xsd=1` : le WSDL décrit 4 opérations, leurs messages, la faute `VulnTrackFault` et l'adresse du service.

### Étape 4 : consommation par un client (proxy généré)
Le `pom.xml` du client exécute `wsimport` (`jaxws-maven-plugin`) sur le WSDL : il génère `ScanService` (interface du port), `ScanService_Service` (fabrique), `ScanReport`, `Host`, `Finding`, `VulnTrackFault`... `SoapClient` n'écrit **aucune** requête SOAP à la main :
```java
ScanService port = new ScanService_Service(wsdlUrl).getScanServicePort();
ImportSummary s = port.importScanReport(report);
```

### Étape 5 : tests (SoapUI) et SOAP Fault
Requêtes prêtes dans `soapui/` (à importer dans SoapUI à partir du WSDL) ; réponses obtenues archivées dans `docs/tests/soap-*-response.xml`.

| Requête | Résultat |
|---|---|
| `importScanReport` avec un rapport valide | HTTP 200, `ImportSummary` (hôtes, nouveaux actifs, constats, doublons) |
| `importScanReport` avec un rapport invalide | HTTP 500, **SOAP Fault** `INVALID_INPUT` avec les 10 violations du XSD |
| `validateReport` | HTTP 200, `valid=false` et liste des erreurs |
| `getAssetRisk` (192.168.1.10) | HTTP 200, score et niveau |
| `getAssetRisk` (IP inconnue) | HTTP 500, **SOAP Fault** `NOT_FOUND` |

Extrait d'un Fault (rapport invalide) :
```xml
<S:Fault>
  <faultcode>S:Server</faultcode>
  <faultstring>Rapport de scan invalide (10 erreur(s))</faultstring>
  <detail>
    <ns2:VulnTrackFault xmlns:ns2="http://soap.vulntrack.fss.tn/">
      <code>INVALID_INPUT</code>
      <details>cvc-pattern-valid: Value 'CVE-24-1' is not facet-valid ... pattern 'CVE-\d{4}-\d{4,}'</details>
      ...
```

> **À insérer :** captures SoapUI (projet créé depuis le WSDL, requête valide, requête avec Fault).

### Étape 6 : objets métier convertis en XML avec JAXB
- Côté serveur : `ScanReport`, `Host`, `ScanFinding` sont annotées JAXB (`@XmlRootElement`, `@XmlAttribute`, `@XmlElement`). Le runtime reçoit le XML SOAP et **désérialise** l'objet.
- Le service **revalide** l'objet par le XSD métier : il le **sérialise** (`Marshaller.setSchema(...)`) et collecte toutes les violations. C'est ce qui permet des contraintes plus fines que le schéma généré automatiquement dans le WSDL.
- Côté client : un document XML est désérialisé en objet généré (`Unmarshaller`) avant l'appel du proxy.

---

## 6. Service REST connecté à la base (critères B1 et B2)

### 6.1 Modèle de données

```mermaid
erDiagram
    ASSET ||--o{ FINDING : "possède"
    VULNERABILITY ||--o{ FINDING : "concerne"
    FINDING ||--o{ TICKET : "génère"
    ASSET { bigint id PK
            varchar hostname
            varchar ip UK
            varchar os
            varchar criticality
            varchar owner }
    VULNERABILITY { bigint id PK
            varchar cve_id UK
            varchar title
            decimal cvss
            varchar severity }
    FINDING { bigint id PK
            bigint asset_id FK
            bigint vulnerability_id FK
            varchar status
            int port
            date detected_at
            date fixed_at }
    TICKET { bigint id PK
            bigint finding_id FK
            varchar assignee
            date due_date
            varchar note
            boolean closed }
```

Contraintes en base (script [`database/schema.sql`](../database/schema.sql)) : `UNIQUE(ip)`, `UNIQUE(cve_id)`, `UNIQUE(asset_id, vulnerability_id)`, clés étrangères, `CHECK` sur la criticité, la sévérité, le statut, le CVSS (0 à 10) et le port.

### 6.2 Endpoints RESTful

| Verbe | URI | Rôle | Codes de statut |
|---|---|---|---|
| GET | `/assets` | lister (filtres `criticality`, `q`) | 200, 400 |
| POST | `/assets` | créer | **201** + en-tête `Location`, 400, 409 |
| GET | `/assets/{id}` | lire | 200, 404 |
| PUT | `/assets/{id}` | modifier | 200, 400, 404, 409 |
| DELETE | `/assets/{id}` | supprimer | **204**, 404, 409 |
| GET | `/assets/{id}/findings` | sous-ressource | 200, 404 |
| CRUD | `/vulnerabilities` | catalogue | idem |
| CRUD | `/findings` | constats | idem |
| PATCH | `/findings/{id}/status` | modification partielle | 200, 400, 404 |
| CRUD | `/tickets` | tickets | idem |
| GET | `/stats/summary`, `/stats/risks` | tableau de bord | 200 |

Bonnes pratiques appliquées : URI qui **nomment des ressources** (noms au pluriel, pas de verbes), verbe HTTP adapté à l'opération, codes de statut précis, JSON en entrée et en sortie, `Location` après création, **format d'erreur uniforme** `{status, error, message, details}`.

### 6.3 Cohérence des données (critère B2)

| Règle | Où | Résultat |
|---|---|---|
| champs obligatoires, formats (IP, CVE, CVSS 0-10, port 1-65535) | couche métier | **400** + liste des violations |
| JSON mal formé ou énumération inconnue | mappeur d'erreurs | **400** |
| ressource absente | couche métier | **404** |
| IP ou CVE déjà existant, couple actif/vulnérabilité en double | couche métier + contrainte en base | **409** |
| supprimer un actif ayant des constats ouverts ; supprimer une vulnérabilité référencée | couche métier | **409** |
| supprimer un actif sans constat actif | transaction : tickets, constats puis actif | **204** |
| sévérité d'une vulnérabilité | toujours **recalculée** depuis le CVSS par le serveur | cohérente |
| passage d'un constat à FIXED | `fixedAt` renseigné automatiquement | cohérent |
| échéance d'un ticket | ne peut pas être dans le passé | **400** |

Les violations de contrainte levées par MySQL sont elles aussi traduites en **409** (filet de sécurité).

### 6.4 Résultats des tests
Script `scripts/test-rest.sh` : **55 contrôles réussis, 0 échec** ([`tests/rest-test-output.txt`](tests/rest-test-output.txt)), exécuté **à la fois** sur le serveur autonome et sur **Tomcat 10.1** (le war se déploie : Jersey détecte `@ApplicationPath("/api")`). Collection Postman équivalente : [`postman/VulnTrack.postman_collection.json`](../postman/VulnTrack.postman_collection.json).

> **À insérer :** captures Postman (Collection Runner, tous les tests au vert).

---

## 7. Interface graphique JavaFX (critère B3)

L'interface **remplace la console** et consomme les deux services. Les erreurs sont présentées clairement : boîte de dialogue pour les erreurs HTTP (message du serveur), texte rouge pour les SOAP Faults, barre d'état.

| Écran | Capture | Service utilisé |
|---|---|---|
| Tableau de bord | ![](captures/gui-01-tableau-de-bord.png) | REST `/stats/summary` |
| Actifs (CRUD) | ![](captures/gui-02-actifs.png) | REST `/assets` |
| Vulnérabilités (CRUD) | ![](captures/gui-03-vulnerabilites.png) | REST `/vulnerabilities` |
| Constats (statut, ticket) | ![](captures/gui-04-constats.png) | REST `/findings`, `/tickets` |
| Tickets | ![](captures/gui-05-tickets.png) | REST `/tickets` |
| Import SOAP | ![](captures/gui-06-import-soap.png) | SOAP |
| Validation : document valide | ![](captures/gui-07-soap-validation-ok.png) | SOAP `validateReport` |
| Validation : erreurs XSD | ![](captures/gui-08-soap-validation-erreurs.png) | SOAP `validateReport` |
| **SOAP Fault** | ![](captures/gui-09-soap-fault.png) | SOAP `importScanReport` |
| Import réussi | ![](captures/gui-10-soap-import-ok.png) | SOAP `importScanReport` |
| Risque d'un actif | ![](captures/gui-11-soap-risque.png) | SOAP `getAssetRisk` |

Les appels réseau s'exécutent dans des tâches asynchrones (`javafx.concurrent.Task`) : l'interface ne se fige pas.

---

## 8. Correspondance services web / applications réparties (critère B6)

### 8.1 Le besoin des applications réparties
Une application répartie est composée de **composants situés sur des machines différentes** qui doivent communiquer, et souvent être écrits dans des langages différents. VulnTrack est répartie par nature : les scanners tournent sur d'autres machines que le serveur central, l'interface JavaFX tourne sur le poste de l'utilisateur, la base MySQL peut être sur une troisième machine. Les **services web** répondent à ce besoin en normalisant la communication sur **HTTP** et **XML/JSON**, avec un **contrat** publié.

### 8.2 Où retrouver chaque notion dans VulnTrack

| Notion du cours | Dans VulnTrack |
|---|---|
| **Service** | `ScanService` (SOAP) et les ressources `AssetResource`, `FindingResource`... (REST) : une fonctionnalité métier exposée à distance |
| **Contrat** | **WSDL + XSD** générés pour le SOAP (`?wsdl`) ; pour le REST, le contrat est l'ensemble des URI, verbes, formats JSON et codes de statut (table du § 6.2) |
| **Proxy** (stub) | le code généré par `wsimport` côté client (`ScanService`, `ScanService_Service`) : le client appelle une méthode Java locale, le proxy fabrique et envoie l'enveloppe SOAP |
| **Skeleton** | le runtime JAX-WS côté serveur : il reçoit l'enveloppe, la convertit en objets (JAXB), appelle `ScanService.importScanReport(...)` et renvoie la réponse (ou le Fault) |
| **Ressource REST** | `/assets`, `/assets/{id}`, `/findings/{id}/status`... : une entité identifiée par une URI, manipulée par les verbes HTTP |
| **Sérialisation** | JAXB (objet ↔ XML) pour le SOAP ; Jackson (objet ↔ JSON) pour le REST |
| **Interopérabilité** | le WSDL permet à un client Python ou .NET d'appeler le service ; le REST est consommable par `curl` ou Postman |

### 8.3 Comparaison avec RMI et CORBA

| | RMI | CORBA | SOAP (VulnTrack) | REST (VulnTrack) |
|---|---|---|---|---|
| Langages | Java uniquement | multi-langages (via IDL) | tous | tous |
| Contrat | interface Java | **IDL** | **WSDL / XSD** | URI + JSON (OpenAPI optionnel) |
| Proxy / skeleton | stub / skeleton (`rmic`, génération dynamique) | stub / skeleton générés par le compilateur IDL | proxy `wsimport` / runtime JAX-WS | pas de proxy obligatoire (client HTTP) |
| Protocole | JRMP (binaire) | IIOP (binaire) | **HTTP + XML (SOAP)** | **HTTP + JSON** |
| Traversée des pare-feux | difficile (ports dynamiques) | difficile | facile (port 80/443) | facile |
| Couplage | fort (même plateforme Java) | moyen, infrastructure lourde (ORB) | faible | très faible |
| Découverte | registre RMI | service de nommage | WSDL (UDDI historique) | liens / documentation |

**Conclusion :** RMI et CORBA couplent fortement client et serveur à une plateforme ou à un ORB et utilisent des protocoles binaires peu adaptés à Internet. Les services web gardent la même idée (interface, proxy, skeleton) mais sur des **standards ouverts** (HTTP, XML) : c'est ce qui rend VulnTrack utilisable par des scanners écrits dans n'importe quel langage.

---

## 9. Difficultés rencontrées et solutions

| Difficulté | Cause | Solution |
|---|---|---|
| `No Persistence provider for EntityManager named vulntrack` au démarrage du REST autonome | le fournisseur JPA est cherché via le ClassLoader de contexte du thread, différent dans les threads du serveur HTTP | `Db` force le ClassLoader de l'application pendant la création de l'`EntityManagerFactory` |
| Routes REST en `/api/api/...` en mode autonome | Jersey applique l'annotation `@ApplicationPath` en plus de l'URI de base | configuration séparée : `VulnTrackApplication` (autonome) et `WebApplication` annotée (Tomcat) |
| `scale has no meaning for SQL floating point types` | `@Column(scale=1)` sur un `Double` | suppression de `scale` (le type `DECIMAL(3,1)` est défini dans le script SQL) |
| `Implementation of Jakarta XML Binding-API has not been found` lors d'un SOAP Fault | deux versions de JAXB (4.0.4 et 4.0.5) sur le classpath et ClassLoader isolé de `exec:java` | exclusion du doublon dans le POM parent ; lancement des serveurs avec `exec:exec` (vrai processus `java`) |
| JavaFX ne démarre pas depuis le classpath | la classe principale hérite de `Application` | classe `Launcher` sans héritage (en plus de `javafx:run`) |

---

## 10. Limites et perspectives
- Pas d'authentification : ajouter JWT (REST) et WS-Security (SOAP) ; HTTPS en production.
- Les CVE sont saisies ou importées ; une synchronisation avec la base publique NVD enrichirait le catalogue.
- Export des rapports (PDF/CSV) et notifications des échéances de tickets.
- Documentation OpenAPI du service REST.

## 11. Conclusion
VulnTrack met en œuvre les trois piliers du cours dans un cas d'usage réaliste : **XML/XSD/XPath** pour modéliser et valider les rapports, **SOAP** pour un échange formel et fortement typé, **REST + base de données** pour la gestion interactive, le tout derrière une **interface JavaFX** et une **couche métier unique**. Les tests automatisés (55 contrôles REST, scénarios SOAP, démonstration XML) montrent que les règles de cohérence sont respectées de bout en bout.

---

## Annexe : lancer le projet
Voir le [README](../README.md) : base de données (`docker compose up -d` ou `schema.sql`), `mvn clean install -DskipTests`, puis `mvn -pl vulntrack-soap exec:exec`, `mvn -pl vulntrack-rest exec:exec` et `mvn -pl vulntrack-client javafx:run`.
