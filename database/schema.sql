-- =====================================================================
--  VulnTrack : script de création de la base + jeu de données de test
--  Compatible MySQL 8.x (et MariaDB 10.5+)
--  Utilisation :  mysql -u root -p < database/schema.sql
-- =====================================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS vulntrack
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE vulntrack;

-- Utilisateur applicatif (identifiants par défaut utilisés par l'application)
CREATE USER IF NOT EXISTS 'vulntrack'@'%' IDENTIFIED BY 'vulntrack';
GRANT ALL PRIVILEGES ON vulntrack.* TO 'vulntrack'@'%';
FLUSH PRIVILEGES;

DROP TABLE IF EXISTS ticket;
DROP TABLE IF EXISTS finding;
DROP TABLE IF EXISTS vulnerability;
DROP TABLE IF EXISTS asset;

-- ---------------------------------------------------------------------
-- Actifs informatiques
-- ---------------------------------------------------------------------
CREATE TABLE asset (
  id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  hostname    VARCHAR(100) NOT NULL,
  ip          VARCHAR(45)  NOT NULL,
  os          VARCHAR(100),
  criticality VARCHAR(10)  NOT NULL DEFAULT 'MEDIUM',
  owner       VARCHAR(100),
  CONSTRAINT uq_asset_ip UNIQUE (ip),
  CONSTRAINT chk_asset_criticality CHECK (criticality IN ('LOW','MEDIUM','HIGH'))
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Catalogue de vulnérabilités (CVE)
-- ---------------------------------------------------------------------
CREATE TABLE vulnerability (
  id          BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
  cve_id      VARCHAR(20)   NOT NULL,
  title       VARCHAR(200)  NOT NULL,
  description TEXT,
  cvss        DECIMAL(3,1)  NOT NULL,
  severity    VARCHAR(10)   NOT NULL,
  CONSTRAINT uq_vuln_cve UNIQUE (cve_id),
  CONSTRAINT chk_vuln_cvss CHECK (cvss BETWEEN 0 AND 10),
  CONSTRAINT chk_vuln_severity CHECK (severity IN ('LOW','MEDIUM','HIGH','CRITICAL'))
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Constats : une vulnérabilité détectée sur un actif
-- ---------------------------------------------------------------------
CREATE TABLE finding (
  id               BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  asset_id         BIGINT      NOT NULL,
  vulnerability_id BIGINT      NOT NULL,
  status           VARCHAR(20) NOT NULL DEFAULT 'OPEN',
  port             INT,
  detected_at      DATE        NOT NULL,
  fixed_at         DATE,
  CONSTRAINT uq_finding UNIQUE (asset_id, vulnerability_id),
  CONSTRAINT fk_finding_asset FOREIGN KEY (asset_id) REFERENCES asset(id),
  CONSTRAINT fk_finding_vuln  FOREIGN KEY (vulnerability_id) REFERENCES vulnerability(id),
  CONSTRAINT chk_finding_status CHECK (status IN ('OPEN','IN_PROGRESS','FIXED','RISK_ACCEPTED')),
  CONSTRAINT chk_finding_port CHECK (port IS NULL OR port BETWEEN 1 AND 65535)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Tickets de correction
-- ---------------------------------------------------------------------
CREATE TABLE ticket (
  id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  finding_id BIGINT       NOT NULL,
  assignee   VARCHAR(100) NOT NULL,
  due_date   DATE         NOT NULL,
  note       VARCHAR(500),
  closed     BOOLEAN      NOT NULL DEFAULT FALSE,
  CONSTRAINT fk_ticket_finding FOREIGN KEY (finding_id) REFERENCES finding(id)
) ENGINE=InnoDB;

-- =====================================================================
--  Jeu de données de test
--  (CVE réelles et connues ; scores CVSS indicatifs, à but de démonstration)
-- =====================================================================
INSERT INTO asset (id, hostname, ip, os, criticality, owner) VALUES
  (1, 'web01',       '192.168.1.10',  'Ubuntu 22.04',        'HIGH',   'Équipe Web'),
  (2, 'db01',        '192.168.1.20',  'Debian 12',           'HIGH',   'Équipe Données'),
  (3, 'fileserver',  '192.168.1.30',  'Windows Server 2019', 'MEDIUM', 'Support IT'),
  (4, 'mail01',      '192.168.1.40',  'Ubuntu 20.04',        'MEDIUM', 'Support IT'),
  (5, 'router-core', '192.168.1.1',   'Cisco IOS',           'HIGH',   'Réseau'),
  (6, 'dev-laptop',  '192.168.1.101', 'Windows 11',          'LOW',    'Développeur'),
  (7, 'app01',       '192.168.1.50',  'Ubuntu 22.04',        'HIGH',   'Équipe Web');

INSERT INTO vulnerability (id, cve_id, title, description, cvss, severity) VALUES
  (1,  'CVE-2021-44228', 'Log4Shell',                  'Exécution de code à distance dans Apache Log4j 2 via JNDI.', 10.0, 'CRITICAL'),
  (2,  'CVE-2014-0160',  'Heartbleed',                 'Fuite de mémoire dans OpenSSL (extension heartbeat).', 7.5, 'HIGH'),
  (3,  'CVE-2017-0144',  'EternalBlue (SMBv1)',        'Exécution de code à distance via SMBv1 de Windows.', 8.1, 'HIGH'),
  (4,  'CVE-2021-34527', 'PrintNightmare',             'Exécution de code via le spouleur d''impression Windows.', 8.8, 'HIGH'),
  (5,  'CVE-2022-22965', 'Spring4Shell',               'Exécution de code à distance dans Spring Framework.', 9.8, 'CRITICAL'),
  (6,  'CVE-2023-44487', 'HTTP/2 Rapid Reset',         'Déni de service via réinitialisation rapide de flux HTTP/2.', 7.5, 'HIGH'),
  (7,  'CVE-2023-4863',  'libwebp heap overflow',      'Dépassement de tampon dans libwebp (images WebP).', 8.8, 'HIGH'),
  (8,  'CVE-2024-3094',  'Porte dérobée xz/liblzma',   'Code malveillant dans les archives xz 5.6.0 et 5.6.1.', 10.0, 'CRITICAL'),
  (9,  'CVE-2024-6387',  'regreSSHion',                'Situation de concurrence dans le démon OpenSSH.', 8.1, 'HIGH'),
  (10, 'CVE-2021-3156',  'Baron Samedit (sudo)',       'Élévation de privilèges via sudoedit.', 7.8, 'HIGH'),
  (11, 'CVE-2022-0847',  'Dirty Pipe',                 'Écrasement de fichiers en lecture seule dans le noyau Linux.', 7.8, 'HIGH'),
  (12, 'CVE-2021-4034',  'PwnKit',                     'Élévation de privilèges via pkexec (polkit).', 7.8, 'HIGH'),
  (13, 'CVE-2019-0708',  'BlueKeep',                   'Exécution de code à distance via RDP.', 9.8, 'CRITICAL'),
  (14, 'CVE-2020-1472',  'Zerologon',                  'Élévation de privilèges via Netlogon.', 10.0, 'CRITICAL'),
  (15, 'CVE-2018-11776', 'Apache Struts OGNL',         'Exécution de code à distance dans Apache Struts.', 8.1, 'HIGH'),
  (16, 'CVE-2017-5638',  'Apache Struts 2 Jakarta',    'Exécution de code via le parseur multipart de Struts 2.', 10.0, 'CRITICAL'),
  (17, 'CVE-2016-5195',  'Dirty COW',                  'Élévation de privilèges par condition de concurrence (noyau Linux).', 7.0, 'HIGH'),
  (18, 'CVE-2014-6271',  'Shellshock',                 'Exécution de commandes via des variables d''environnement Bash.', 9.8, 'CRITICAL'),
  (19, 'CVE-2023-38545', 'curl SOCKS5 heap overflow',  'Dépassement de tampon dans la négociation SOCKS5 de curl.', 9.8, 'CRITICAL'),
  (20, 'CVE-2022-3602',  'OpenSSL punycode',           'Dépassement de tampon lors de la vérification de certificats.', 7.5, 'HIGH'),
  (21, 'CVE-2020-0601',  'CurveBall',                  'Usurpation de certificats (CryptoAPI Windows).', 8.1, 'HIGH'),
  (22, 'CVE-2023-48795', 'Terrapin (SSH)',             'Troncature de préfixe dans le protocole SSH.', 5.9, 'MEDIUM'),
  (23, 'CVE-2023-5678',  'OpenSSL DH lent',            'Vérification de clés Diffie-Hellman excessivement longue.', 5.3, 'MEDIUM'),
  (24, 'CVE-2023-2650',  'OpenSSL OID ASN.1',          'Déni de service via le traitement d''identifiants d''objet.', 6.5, 'MEDIUM');

INSERT INTO finding (id, asset_id, vulnerability_id, status, port, detected_at, fixed_at) VALUES
  (1,  1, 1,  'OPEN',          8080, '2026-11-02', NULL),
  (2,  1, 5,  'IN_PROGRESS',   8080, '2026-11-02', NULL),
  (3,  1, 6,  'OPEN',          443,  '2026-11-10', NULL),
  (4,  1, 9,  'OPEN',          22,   '2026-11-18', NULL),
  (5,  2, 10, 'OPEN',          NULL, '2026-11-05', NULL),
  (6,  2, 12, 'FIXED',         NULL, '2026-11-05', '2026-11-20'),
  (7,  2, 11, 'OPEN',          NULL, '2026-11-12', NULL),
  (8,  3, 3,  'OPEN',          445,  '2026-11-03', NULL),
  (9,  3, 14, 'IN_PROGRESS',   445,  '2026-11-03', NULL),
  (10, 3, 4,  'FIXED',         445,  '2026-10-20', '2026-11-15'),
  (11, 4, 2,  'FIXED',         443,  '2026-10-15', '2026-10-30'),
  (12, 4, 8,  'OPEN',          22,   '2026-11-25', NULL),
  (13, 4, 22, 'OPEN',          22,   '2026-11-25', NULL),
  (14, 5, 18, 'RISK_ACCEPTED', 80,   '2026-10-01', NULL),
  (15, 6, 13, 'OPEN',          3389, '2026-11-28', NULL),
  (16, 6, 7,  'OPEN',          NULL, '2026-11-28', NULL),
  (17, 7, 16, 'IN_PROGRESS',   8080, '2026-11-08', NULL),
  (18, 7, 17, 'FIXED',         NULL, '2026-10-25', '2026-11-10'),
  (19, 7, 24, 'OPEN',          443,  '2026-11-22', NULL),
  (20, 1, 23, 'OPEN',          443,  '2026-11-22', NULL);

INSERT INTO ticket (id, finding_id, assignee, due_date, note, closed) VALUES
  (1, 2,  'alice', '2026-12-15', 'Mettre à jour Spring Framework (5.3.18 ou plus récent).', FALSE),
  (2, 9,  'bob',   '2026-12-10', 'Appliquer le correctif Netlogon et activer le mode d''application.', FALSE),
  (3, 17, 'carol', '2026-12-20', 'Migrer vers une version corrigée de Struts 2.', FALSE),
  (4, 6,  'dave',  '2026-11-20', 'Correctif appliqué et vérifié.', TRUE);
