FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace
COPY . .

RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre-jammy

RUN groupadd --system nextgenpos \
    && useradd --system --gid nextgenpos --home-dir /app nextgenpos

WORKDIR /app
COPY --from=build /workspace/mis-boot/target/mis-boot-*.jar /app/app.jar

RUN chown -R nextgenpos:nextgenpos /app

USER nextgenpos
EXPOSE 8080

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
