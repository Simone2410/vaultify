# ---------- FASE 1: compilazione ----------
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /src

# Prima solo il pom, cosi' le dipendenze restano in cache
COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src

RUN mvn -B package -DskipTests

# ---------- FASE 2: immagine finale ----------
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /src/target/quarkus-app/ ./

# Cartella dei brani: deve essere dell'utente "quarkus", altrimenti l'upload da' "Permission denied".
# Il volume Docker eredita questi permessi la prima volta che viene creato.
RUN useradd --system quarkus \
    && mkdir -p /data/music \
    && chown quarkus /data/music
USER quarkus

EXPOSE 8080

CMD ["java", "-jar", "quarkus-run.jar"]