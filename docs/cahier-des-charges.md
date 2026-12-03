# Cahier des charges

## VulnTrack : plateforme orientée services de gestion des vulnérabilités

**Matière :** Architecture SOA et services web, LSI3, Faculté des Sciences de Sfax
**Année universitaire :** 2026-2027
**Type de projet :** mini-projet (XML, SOAP, REST)
**Équipe :** à compléter (nom(s), prénom(s))
**Version :** 1.1, 02/12/2026 (mise à jour après réalisation)

---

## 1. Présentation du projet

### 1.1 Contexte
Une organisation possède de nombreux actifs informatiques (serveurs, applications web, équipements réseau). Des scanners de vulnérabilités (OpenVAS, Nessus, etc.) produisent régulièrement des rapports, souvent au format XML, listant les failles détectées (identifiant CVE, score CVSS). Sans outil central, ces rapports restent dispersés : on ne sait pas quelles failles sont critiques, qui les traite, ni si elles sont corrigées.

### 1.2 Problématique
Comment centraliser, valider, suivre et prioriser les vulnérabilités de plusieurs machines, en permettant à des outils hétérogènes (scanners, scripts) et à des utilisateurs humains d'interagir avec le même système ?

### 1.3 Objectif
Concevoir et réaliser **VulnTrack**, une application orientée services qui :
- **ingère** des rapports de scan XML validés par un contrat strict (service SOAP) ;
- **gère** les actifs, vulnérabilités, constats et tickets de correction (service REST connecté à MySQL) ;
- **présente** les résultats dans une interface graphique JavaFX.

L'outil est **purement défensif** : il stocke et analyse des résultats, il ne scanne ni n'attaque aucun système.

### 1.4 Valeur ajoutée et originalité
- Domaine réel (cybersécurité) et normes réelles : CVE, CVSS.
- Rapports XML validés par XSD avec contraintes métier.
- Calcul d'un **score de risque** par actif (CVSS × criticité de l'actif).
- Deux styles de services justifiés par leur usage : SOAP pour l'échange formel machine à machine, REST pour la gestion interactive.

---

## 2. Utilisateurs

| Acteur | Rôle | Besoins |
|---|---|---|
| Analyste sécurité | Importe les rapports, trie les failles | Import fiable, filtres, changement de statut |
| Administrateur système / développeur | Corrige les failles | Voir ses tickets, marquer « corrigé » |
| Responsable | Pilote le risque | Tableau de bord, actifs les plus risqués |
| Scanner / script externe | Client machine | Contrat WSDL stable, réponses typées, erreurs explicites |

---

## 3. Périmètre

### 3.1 Inclus
- Document XML, schéma XSD et requêtes XPath (JAXP).
- Service SOAP (Jakarta XML Web Services + JAXB) avec WSDL, client à proxy généré, SOAP Fault.
- Service REST (JAX-RS / Jersey) avec persistance MySQL (JPA/Hibernate).
- Interface JavaFX consommant les deux services.
- Script SQL de création et jeu de données de test.
- Rapport PDF, vidéo explicative, dépôt GitHub, fiches de feedback.

### 3.2 Exclus
- Scan réel de réseaux ou exploitation de failles.
- Synchronisation complète avec la base NVD (au plus un jeu d'environ 20 CVE de test).
- Authentification avancée (option bonus : JWT).

---

## 4. Exigences fonctionnelles

### 4.1 Gestion des actifs (REST)
- **RF1** Créer, consulter, modifier, supprimer un actif (hostname, IP, OS, criticité, responsable).
- **RF2** Lister les actifs avec recherche et filtre par criticité.
- **RF3** Interdire la suppression d'un actif ayant des constats ouverts (409).

### 4.2 Catalogue de vulnérabilités (REST)
- **RF4** CRUD sur les vulnérabilités (CVE, titre, description, score CVSS, sévérité).
- **RF5** Sévérité déduite du CVSS : 0.1–3.9 faible, 4.0–6.9 moyenne, 7.0–8.9 élevée, 9.0–10 critique.
- **RF6** Unicité de l'identifiant CVE.

### 4.3 Constats (REST)
- **RF7** Un constat relie un actif à une vulnérabilité (couple unique).
- **RF8** Cycle de statut : OUVERT → EN_COURS → CORRIGÉ ou RISQUE_ACCEPTÉ.
- **RF9** Consulter les constats d'un actif (`/assets/{id}/findings`).

### 4.4 Tickets de correction (REST)
- **RF10** Créer un ticket pour un constat (assigné, échéance, commentaire), le modifier, le clôturer.

### 4.5 Import et analyse (SOAP)
- **RF11** `importScanReport` : recevoir un rapport XML (objets JAXB), créer ou mettre à jour actifs, vulnérabilités et constats, renvoyer un résumé (nouveaux, doublons, rejetés).
- **RF12** `validateReport` : valider un rapport par rapport au XSD sans l'enregistrer.
- **RF13** `getAssetRisk` : calculer le score de risque d'un actif.
- **RF14** Toute donnée invalide déclenche un **SOAP Fault** explicite (CVE mal formé, CVSS hors plage, IP invalide).

### 4.6 Statistiques (REST)
- **RF15** `/stats/summary` : nombre de constats par sévérité et par statut, top 5 des actifs à risque.

### 4.7 Interface JavaFX
- **RF16** Tableau de bord (graphique par sévérité, top actifs risqués).
- **RF17** Écrans de gestion des actifs, constats, tickets (CRUD complet).
- **RF18** Import d'un rapport XML via le service SOAP, avec affichage du résumé ou du message de Fault.
- **RF19** Messages d'erreur clairs pour toute réponse 4xx/5xx ou Fault.

---

## 5. Partie A1 : XML, XSD, XPath

### 5.1 Document XML (exemple)
```xml
<scanReport scanner="OpenVAS" date="2026-12-01">
  <host ip="192.168.1.10" hostname="web01">
    <finding cve="CVE-2024-3094" cvss="9.8" port="443"/>
    <finding cve="CVE-2023-4863" cvss="8.8" port="80"/>
  </host>
</scanReport>
```

### 5.2 Contraintes XSD
| Champ | Contrainte |
|---|---|
| `cve` | motif `CVE-\d{4}-\d{4,}` |
| `cvss` | décimal entre 0.0 et 10.0 |
| `ip` | motif IPv4 |
| `port` | entier de 1 à 65535 |
| `date` | type `xs:date` |
| `scanner` | énumération (OpenVAS, Nessus, Nmap, Autre) |

### 5.3 Requêtes XPath (via JAXP)
- `//finding[@cvss >= 9]` : failles critiques.
- `//host[@ip='192.168.1.10']/finding/@cve` : CVE d'une machine.
- `count(//finding)` : nombre total.
- `//host[finding[@cvss > 7]]/@hostname` : machines ayant une faille élevée.

Un programme de démonstration valide un fichier correct et un fichier erroné, puis exécute ces requêtes.

---

## 6. Architecture

### 6.1 Vue d'ensemble
```
 [Scanner / script] --SOAP (XML)--> [Service SOAP] --\
                                                      +--> [Couche métier] --> [JPA/Hibernate] --> MySQL
 [Client JavaFX]  --REST (JSON)---> [Service REST] --/
 [Client JavaFX]  --SOAP (proxy)--> [Service SOAP]
```

### 6.2 Séparation des couches
- **Modèle :** entités JPA et classes JAXB.
- **Métier :** règles de validation, calcul de sévérité et de risque, détection de doublons.
- **Service :** points d'accès SOAP et REST, sans logique métier propre.

### 6.3 Modules Maven
| Module | Contenu |
|---|---|
| `vulntrack-model` | entités JPA, classes JAXB |
| `vulntrack-business` | services métier, exceptions |
| `vulntrack-soap` | service JAX-WS, WSDL, XSD |
| `vulntrack-rest` | ressources JAX-RS (Jersey), war pour Tomcat 10 |
| `vulntrack-client` | proxy généré par wsimport, client REST, interface JavaFX |
| `xml-demo` | XML, XSD, démo JAXP/XPath |

### 6.4 Justification SOAP / REST
- **SOAP pour l'import :** contrat formel (WSDL + XSD), typage strict, erreurs structurées (Fault), adapté aux échanges entre machines et aux outils d'entreprise.
- **REST pour la gestion :** ressources et verbes HTTP, JSON léger, simple à consommer depuis une interface.

---

## 7. Partie A3 : cycle de vie du service SOAP

| Étape | Livrable |
|---|---|
| Exposition | classe annotée `@WebService`, `@WebMethod`, `@WebParam` |
| Publication | `Endpoint.publish(...)`, accès à `?wsdl` et au XSD généré |
| Consommation | client avec proxy généré par `wsimport` |
| Test | projet SoapUI avec cas nominal et cas d'erreur |
| Erreurs | exception métier mappée en SOAP Fault |
| JAXB | marshalling et unmarshalling de `ScanReport`, `Host`, `Finding` |

---

## 8. Parties B1 et B2 : service REST et CRUD

### 8.1 Ressources

| Verbe | URI | Rôle | Codes |
|---|---|---|---|
| GET | `/assets` | lister | 200 |
| POST | `/assets` | créer | 201 + Location, 400, 409 |
| GET | `/assets/{id}` | lire | 200, 404 |
| PUT | `/assets/{id}` | modifier | 200, 400, 404 |
| DELETE | `/assets/{id}` | supprimer | 204, 404, 409 |
| GET | `/assets/{id}/findings` | constats d'un actif | 200, 404 |
| CRUD | `/vulnerabilities` | catalogue | idem |
| CRUD | `/findings` | constats | idem |
| PATCH | `/findings/{id}/status` | changer le statut | 200, 400, 404 |
| CRUD | `/tickets` | tickets | idem |
| GET | `/stats/summary` | statistiques | 200 |

### 8.2 Cohérence des données
- Validation des entrées par la couche métier (champs obligatoires, formats, plages) : 400 avec message JSON.
- Ressource absente : 404.
- Violation de contrainte (doublon, clé étrangère) : 409.
- Format d'erreur JSON uniforme.
- Requêtes paramétrées via JPA (protection contre l'injection SQL).

### 8.3 Modèle de données

| Table | Champs principaux |
|---|---|
| `asset` | id, hostname, ip (unique), os, criticality, owner |
| `vulnerability` | id, cve_id (unique), title, description, cvss, severity |
| `finding` | id, asset_id, vulnerability_id, status, detected_at, fixed_at, unique(asset_id, vulnerability_id) |
| `ticket` | id, finding_id, assignee, due_date, comment, closed |

Le script `database/schema.sql` crée les tables et insère un jeu de test (7 actifs, 24 vulnérabilités, 20 constats, 4 tickets).

---

## 9. Exigences non fonctionnelles
- **Interopérabilité :** contrat WSDL consommable par un client non Java.
- **Fiabilité :** aucune donnée invalide n'est persistée.
- **Sécurité :** requêtes paramétrées, validation systématique, aucun secret dans le dépôt (configuration d'exemple fournie).
- **Maintenabilité :** modules séparés, code documenté.
- **Portabilité :** installation décrite dans le README, sans dossier `target/`.
- **Performance :** réponses inférieures à 1 s pour un jeu de test normal.

---

## 10. Environnement technique

| Domaine | Choix |
|---|---|
| Langage et build | Java 17, Maven |
| XML | JAXP (XSD, XPath) |
| SOAP | Jakarta XML Web Services, JAXB, SoapUI |
| REST | JAX-RS (Jersey), Tomcat 10, Postman |
| Base de données | MySQL avec JPA/Hibernate |
| Interface | JavaFX |
| Versionnement | Git et GitHub |

---

## 11. Partie B6 : lien avec les applications réparties
- **Besoin :** les scanners et l'interface s'exécutent sur des machines différentes du serveur central.
- **Service :** SOAP (`ScanService`) et REST (ressources).
- **Contrat :** WSDL et XSD côté SOAP, URI et JSON côté REST.
- **Proxy et skeleton :** le client généré par `wsimport` joue le rôle de proxy, le runtime JAX-WS côté serveur celui de skeleton.
- **Comparaison :** par rapport à RMI et CORBA (protocoles binaires, IDL, couplage à la plateforme), HTTP et XML garantissent l'interopérabilité entre langages et pare-feux.

---

## 12. Livrables

| # | Livrable | Contenu |
|---|---|---|
| 1 | Dépôt GitHub | code source sans `target/`, README (installation, lancement), script SQL avec données |
| 2 | Fichiers XML et XSD | exemples valides et invalides |
| 3 | Rapport PDF | sujet, schéma d'architecture, choix techniques, description des services, captures de tests, lien services web / applications réparties |
| 4 | Vidéo | architecture, justification des choix, démonstration (durée à confirmer) |
| 5 | Fiches de feedback | retours donnés aux autres équipes |

---

## 13. Correspondance avec la grille d'évaluation

| Critère | Où il est couvert |
|---|---|
| Technologies XML (/2) | section 5, module `xml-demo` |
| Notions du cours (/2) | sections 6 et 11 |
| SOAP Jakarta / JAXB (/2) | section 7, module `vulntrack-soap` |
| REST avec BD (/2) | section 8, module `vulntrack-rest` |
| Exploitation du CRUD (/2) | section 8.1 et 8.2 |
| Interface graphique (/2) | RF16 à RF19, JavaFX |
| Vidéo explicative (/2) | livrable 4 |
| Choix du sujet (/2) | sections 1.4 et 2 |
| Services web et applications réparties (/2) | section 11 |
| Évaluation par les pairs (/2) | livrable 5 |

---

## 14. Planning prévisionnel

| Semaine | Tâches |
|---|---|
| 1 | Dépôt, script SQL, XML, XSD, XPath |
| 2 | Entités JPA, couche métier |
| 3 | Service SOAP, WSDL, client, tests SoapUI |
| 4 | Service REST, tests Postman |
| 5 | Interface JavaFX |
| 6 | Rapport, vidéo, README, relecture, fiches de feedback |

---

## 15. Risques et mesures

| Risque | Mesure |
|---|---|
| Incompatibilité entre versions Jakarta (namespaces `jakarta.*`) | fixer les versions dans le `pom.xml` parent |
| Déploiement Tomcat 10 | tester tôt avec un war minimal |
| Retard sur l'interface | commencer par un écran CRUD simple, enrichir ensuite |
| Données de test insuffisantes | préparer le script SQL dès la semaine 1 |
| Vidéo trop longue | écrire un scénario chronométré |
