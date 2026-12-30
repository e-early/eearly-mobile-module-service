FROM maven:3.9.9-eclipse-temurin-23 AS build

WORKDIR /build

COPY . .

RUN mvn -B -ntp clean package -DskipTests

FROM eclipse-temurin:23-jdk

WORKDIR /app

COPY --from=build /build/eearly/target/eearly.jar eearly.jar

CMD ["java", "-jar", "/app/eearly.jar"]
