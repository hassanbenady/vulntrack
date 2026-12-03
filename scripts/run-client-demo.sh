#!/usr/bin/env bash
# Démonstration en console des clients REST et SOAP (proxy généré par wsimport).
# Prérequis : base MySQL, service SOAP et service REST démarrés ; projet compilé (mvn install).
set -e
cd "$(dirname "$0")/.."
mvn -q -B -pl vulntrack-client dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
java -cp "vulntrack-client/target/classes:$(cat vulntrack-client/target/classpath.txt)" tn.fss.vulntrack.client.ClientDemo
