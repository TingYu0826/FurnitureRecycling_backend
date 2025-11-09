# 第一步：用 Maven 建置專案
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

# 先複製 pom.xml，下載相依，加快之後 build 速度
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline

# 再複製原始碼，正式 build
COPY src ./src
RUN mvn -q -DskipTests clean package

# 第二步：用比較輕量的 JRE 跑
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# 從上一階段複製打包好的 jar
COPY --from=build /app/target/Furniture-recycling-backend-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

# 啟動 Spring Boot
ENTRYPOINT ["java","-jar","/app.jar"]
