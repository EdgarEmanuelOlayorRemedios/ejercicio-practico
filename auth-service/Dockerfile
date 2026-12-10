FROM eclipse-temurin:21-jdk-jammy AS builder

WORKDIR /build

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY auth-service/pom.xml auth-service/pom.xml
COPY auth-service/src/ auth-service/src/

RUN chmod +x mvnw

RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp -f auth-service/pom.xml clean package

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
    /build/auth-service/target/auth-service-*.jar \
    /app/app.jar

USER appuser

EXPOSE 8083

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
