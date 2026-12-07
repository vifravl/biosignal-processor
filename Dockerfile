FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
COPY test_data/raw_signal.txt ./test_data/raw_signal.txt
RUN mvn -B -ntp clean package

FROM eclipse-temurin:17-jre-jammy AS runtime
WORKDIR /app
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl fontconfig fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 biosignal \
    && useradd --uid 10001 --gid 10001 --no-create-home --shell /usr/sbin/nologin biosignal
COPY --from=build /build/target/biosignal-processor-1.0.0.jar /app/app.jar
ENV SERVER_ADDRESS=0.0.0.0 SERVER_PORT=8000
EXPOSE 8000
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
