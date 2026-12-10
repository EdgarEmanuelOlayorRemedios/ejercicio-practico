FROM eclipse-temurin:21-jdk-jammy AS builder

WORKDIR /build

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY driver-service/pom.xml driver-service/pom.xml
COPY driver-service/src/ driver-service/src/

RUN chmod +x mvnw

RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp -f driver-service/pom.xml clean package

FROM eclipse-temurin:21-jre-jammy AS runtime

WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 appgroup \
    && useradd --uid 10001 \
       --gid appgroup \
       --no-create-home \
       --shell /usr/sbin/nologin appuser

COPY --from=builder --chown=appuser:appgroup \
    /build/driver-service/target/driver-service-*.jar \
    /app/app.jar

USER appuser

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
