FROM gradle:8.12.1-jdk17 AS build
USER gradle
RUN mkdir -p /home/gradle/project
WORKDIR /home/gradle/project
COPY --chown=gradle:gradle build.gradle settings.gradle gradle.properties ./
COPY --chown=gradle:gradle src ./src
COPY --chown=gradle:gradle test_data/raw_signal.txt ./test_data/raw_signal.txt
RUN gradle --no-daemon clean build

FROM eclipse-temurin:17-jre-jammy AS runtime
WORKDIR /app
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl fontconfig fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 biosignal \
    && useradd --uid 10001 --gid 10001 --no-create-home --shell /usr/sbin/nologin biosignal
COPY --from=build /home/gradle/project/build/libs/app.jar /app/app.jar
ENV SERVER_ADDRESS=0.0.0.0 SERVER_PORT=8000
EXPOSE 8000
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
