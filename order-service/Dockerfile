FROM eclipse-temurin:21-jdk-jammy AS builder

WORKDIR /build

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY order-service/pom.xml order-service/pom.xml
COPY order-service/src/ order-service/src/

RUN chmod +x mvnw

RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp -f order-service/pom.xml clean package

FROM eclipse-temurin:21-jre-jammy AS runtime

WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 appgroup \
    && useradd --uid 10001 \
       --gid appgroup \
       --no-create-home \
       --shell /usr/sbin/nologin appuser \
    && mkdir -p /app/uploads \
    && chown appuser:appgroup /app/uploads

COPY --from=builder --chown=appuser:appgroup \
    /build/order-service/target/order-service-*.jar \
    /app/app.jar

USER appuser

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
