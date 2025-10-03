FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY . .
RUN mvn -q -DskipTests package

FROM eclipse-temurin:17-jre
RUN apt-get update && apt-get install -y jq time python3 && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /workspace/engine-cli/target/engine-cli-0.1.0-SNAPSHOT-shaded.jar /app/engine.jar
COPY docker-entrypoint.sh /app/entrypoint.sh
RUN chmod +x /app/entrypoint.sh
ENTRYPOINT ["/app/entrypoint.sh"]
