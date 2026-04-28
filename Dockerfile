FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /app
COPY pom.xml .
COPY src ./src

RUN mvn -q -DskipTests package

FROM eclipse-temurin:17-jre

WORKDIR /app
COPY --from=build /app/target/classes ./target/classes
COPY --from=build /app/target/dependency ./target/dependency
COPY src/main/webapp ./src/main/webapp

ENV PORT=10000
ENV CONTEXT_PATH=""

EXPOSE 10000

CMD ["sh", "-c", "java -cp target/classes:target/dependency/* com.smartwater.AppLauncher"]
