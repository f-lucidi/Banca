# syntax=docker/dockerfile:1
# =============================================================================
# Immagine del backend Banca: WildFly 26 con il BancaEAR deployato.
# Build MULTI-STAGE: niente binari nel repo, l'.ear si costruisce qui dentro.
# =============================================================================

# ---- Stage 1: compila l'EAR con Maven ---------------------------------------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
# copio tutto il progetto (i moduli + i pom) e costruisco l'intero reactor
COPY . .
# --mount=type=cache: la .m2 sopravvive tra una build e l'altra (cache di BuildKit,
# NON finisce nell'immagine), cosi' i cambi di sorgente non ri-scaricano le
# dipendenze. Funziona col reactor multi-modulo senza copiare i pom a mano.
RUN --mount=type=cache,target=/root/.m2 \
      mvn -q -B -DskipTests clean package
# scarico il driver JDBC Oracle (stessa versione del pom) in un percorso noto,
# cosi' lo stage 2 lo prende senza doverlo committare nel repo. Stessa cache .m2:
# se il package sopra l'ha gia' preso, qui e' un hit immediato.
RUN --mount=type=cache,target=/root/.m2 \
      mvn -q -B dependency:copy \
      -Dartifact=com.oracle.database.jdbc:ojdbc11:23.4.0.24.05 \
      -DoutputDirectory=/drivers

# ---- Stage 2: WildFly con l'app deployata -----------------------------------
FROM quay.io/wildfly/wildfly:26.1.3.Final-jdk17
# Driver Oracle + datasource: deployati "as-is" (nessun modulo/CLI da configurare).
# WildFly registra il driver dal jar e il *-ds.xml gli si aggancia per nome.
COPY --from=build /drivers/ojdbc11-23.4.0.24.05.jar $JBOSS_HOME/standalone/deployments/ojdbc11.jar
COPY docker/banca-ds.xml                            $JBOSS_HOME/standalone/deployments/banca-ds.xml
# l'applicazione
COPY --from=build /src/BancaEAR/target/BancaEAR.ear $JBOSS_HOME/standalone/deployments/BancaEAR.ear

EXPOSE 8080
# -b 0.0.0.0: WildFly ascolta su tutte le interfacce, altrimenti dall'esterno
# del container (i colleghi) non lo si raggiunge.
CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0"]
