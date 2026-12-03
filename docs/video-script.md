# Script de la vidéo explicative (critère B4)

**Durée visée : 7 à 8 minutes** (la durée exacte est « à confirmer » dans le sujet : vérifier auprès de l'enseignant et adapter).
**Matériel :** enregistreur d'écran (OBS Studio), micro. Préparer : base MySQL lancée, services SOAP et REST démarrés, interface JavaFX ouverte, SoapUI et Postman prêts, base remise à zéro avec `schema.sql`.

| Temps | Séquence | À montrer à l'écran | Ce qu'il faut dire |
|---|---|---|---|
| 0:00 - 0:45 | **Introduction** | diapo ou README | le problème (rapports de scan dispersés), les utilisateurs (analyste, administrateur, responsable, scanner), ce qui distingue le sujet (CVE/CVSS, XML validé, score de risque) |
| 0:45 - 2:00 | **Architecture** | le schéma Mermaid du README | les 3 couches (modèle, métier, service) ; **deux services qui partagent la même couche métier** ; pourquoi SOAP pour l'ingestion (contrat formel, typage, Fault, machine à machine) et REST pour la gestion (CRUD, JSON, simple) |
| 2:00 - 3:00 | **XML, XSD, XPath** | `scan-report.xsd`, puis `mvn -pl xml-demo exec:exec` | restrictions du XSD (pattern CVE, CVSS 0-10, IPv4, port) ; document valide / invalide (10 erreurs) ; 2 ou 3 requêtes XPath |
| 3:00 - 4:45 | **SOAP : cycle de vie** | `ScanService.java` (annotations) → `?wsdl` dans le navigateur → SoapUI (requête valide puis invalide) | `@WebService/@WebMethod/@WebParam` ; publication ; WSDL et XSD générés ; **proxy généré par wsimport** (= proxy) et runtime JAX-WS (= skeleton) ; JAXB objet ↔ XML ; montrer le **SOAP Fault** `INVALID_INPUT` |
| 4:45 - 6:00 | **REST + base de données** | Postman (Collection Runner, tout vert) ; table `finding` dans MySQL ; une requête 409 et une 404 | URI = ressources, verbes, codes (201 + Location, 204, 400, 404, 409) ; JPA/Hibernate ; **pourquoi MySQL** (relationnel, contraintes d'unicité et de clés étrangères) ; cohérence : sévérité recalculée, suppression refusée si constats ouverts |
| 6:00 - 7:15 | **Démo de l'application** | JavaFX : tableau de bord → ajouter un actif → changer un statut de constat → créer un ticket → onglet Import SOAP : exemple invalide (Fault en rouge) puis exemple valide → retour au tableau de bord (chiffres mis à jour) | l'interface remplace la console ; erreurs affichées clairement ; appels asynchrones |
| 7:15 - 8:00 | **Choix technologiques et lien avec les applications réparties** | tableau du rapport (§ 3 et § 8) | pourquoi JavaFX (consomme directement le proxy Java), pourquoi Jersey/Tomcat 10 ; lien avec RMI/CORBA : même idée (interface, proxy, skeleton) mais sur HTTP/XML, interopérable |
| 8:00 - 8:20 | **Conclusion** | diapo | ce qui a été réalisé, limites (pas d'authentification) et perspectives (JWT, WS-Security, NVD) |

## Conseils
- Répéter une fois sans enregistrer ; parler lentement.
- Zoomer l'affichage (police de la console, SoapUI) pour que tout soit lisible.
- Ne pas lire le code ligne par ligne : montrer 2 ou 3 extraits significatifs.
- Insister sur les **justifications** (« pourquoi SOAP ici », « pourquoi cette base », « pourquoi cette interface ») : c'est ce que demande le critère B4.
- Exporter en MP4, vérifier le son, déposer le lien (ou le fichier) avec le dépôt GitHub.
