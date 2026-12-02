# Etapa 1: compila e empacota a API com Maven (JDK 17).
FROM eclipse-temurin:17-jdk AS build
WORKDIR /workspace

# Dependências primeiro: esta camada só é refeita quando o pom.xml muda.
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline

COPY src src
RUN ./mvnw -B -ntp -DskipTests package

# Etapa 2: imagem final só com o JRE e o jar, executando sem privilégios de root.
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --uid 10001 --no-create-home territorio
COPY --from=build /workspace/target/territorio-api-*.jar app.jar
USER territorio
EXPOSE 8081
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
