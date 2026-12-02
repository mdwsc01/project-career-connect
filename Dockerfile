FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN groupadd --gid 10001 careerconnect && \
    useradd --uid 10001 --gid careerconnect --no-create-home careerconnect && \
    install -d -o careerconnect -g careerconnect /app/uploads
COPY --from=build /build/target/careerconnect-*.jar /app/app.jar
USER careerconnect
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
