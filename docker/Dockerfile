# 1단계: 테스트·빌드
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /app
# Gradle 설정과 소스 복사
COPY gradlew build.gradle settings.gradle ./
COPY gradle gradle
COPY src src
# 테스트 후 jar 생성, 테스트가 실패하면 이미지 빌드도 실패
# gradlew 실행 권한이 없어도 되도록 sh로 실행
RUN sh gradlew test bootJar

# 2단계: 실행
FROM eclipse-temurin:25-jre-alpine
EXPOSE 8080
COPY --from=build /app/build/libs/app.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
