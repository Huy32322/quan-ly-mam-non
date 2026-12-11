# Backend Spring Boot cho Render (Docker). Build: docker build -t mamnon-backend ./backend
# Biến môi trường cần đặt khi chạy: xem docs/TRIEN_KHAI.md (DB_*, JWT_SECRET, CORS_ORIGINS, COOKIE_SECURE, CLOUDINARY_*...)

# ---- Giai đoạn 1: build jar (bỏ test: test tích hợp cần SQL Server, đã chạy ở scripts/kiem-tra.ps1)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
RUN mvn -q -B package -DskipTests && cp target/*.jar /src/app.jar

# ---- Giai đoạn 2: chỉ JRE + jar, chạy bằng user thường
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 --home /app mamnon \
    && mkdir -p /app/uploads /app/hop-thu-dev && chown -R mamnon /app
COPY --from=build /src/app.jar /app/app.jar
USER mamnon
# Render free: 512 MB RAM -> heap theo % RAM của container, GC đơn luồng cho gọn bộ nhớ
ENV SPRING_PROFILES_ACTIVE=prod \
    TZ=Asia/Ho_Chi_Minh \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -XX:TieredStopAtLevel=1"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
