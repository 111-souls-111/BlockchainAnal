FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
RUN useradd --create-home --uid 10001 --user-group builder \
    && chown builder:builder /build
ENV HOME=/home/builder
USER builder
COPY --chown=builder:builder pom.xml .
RUN mvn -B -q -DskipTests dependency:go-offline
COPY --chown=builder:builder src ./src
RUN mvn -B -q -DskipTests package

FROM build AS test
ENTRYPOINT ["mvn", "-B"]
CMD ["test"]

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN apk add --no-cache bash \
    && adduser -D -u 10001 appuser
COPY --from=build /build/target/blockchainAnal-1.0-SNAPSHOT.jar /app/target/blockchainAnal-1.0-SNAPSHOT.jar
COPY scripts/anal /app/scripts/anal
RUN mkdir -p /app/logs /app/data \
    && chmod +x /app/scripts/anal \
    && chown -R appuser:appuser /app
USER appuser
ENTRYPOINT ["/app/scripts/anal"]
