FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

# 複製 pom.xml 並預先下載相依，加快 build
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline

# 複製原始碼並打包
COPY src ./src
RUN mvn -q -DskipTests clean package spring-boot:repackage

# ========= Run Stage =========
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# 把實際產生的 jar 複製進來並命名為 app.jar
COPY --from=build /app/target/Furniture-recycling-backend-0.0.1-SNAPSHOT.jar /app/app.jar

EXPOSE 8080

# 注意：這裡是 app.jar（相對路徑），對應 /app/app.jar
ENTRYPOINT ["java","-jar","app.jar"]
