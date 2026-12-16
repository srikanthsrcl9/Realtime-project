FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY pom.xml .
RUN mvn -B -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests clean package

FROM eclipse-temurin:17-jre AS app-runtime
WORKDIR /app

COPY --from=build /workspace/target/shop-1.0.0.jar ./app.jar

EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=5s --start-period=45s --retries=12 \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8080 && printf "GET /api/products HTTP/1.0\r\nHost: localhost\r\nConnection: close\r\n\r\n" >&3 && IFS= read -r status <&3 && [[ "$status" == *"200"* ]]'

ENTRYPOINT ["java", "-jar", "/app/app.jar"]

FROM app-runtime AS backend
ENV SPRING_PROFILES_ACTIVE=backend

FROM app-runtime AS cart
ENV SPRING_PROFILES_ACTIVE=cart
