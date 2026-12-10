# Build stage: Render tu build jar tu code (khong can commit file target/*.jar len git)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -B clean package -DskipTests

# Run stage: JRE nhe + tesseract de OCR doc gia tu anh ngay tren server,
# khong can OPENAI_API_KEY (neu co key thi app uu tien OpenAI vision truoc).
FROM eclipse-temurin:17-jre
RUN apt-get update \
  && apt-get install -y --no-install-recommends \
    tesseract-ocr \
    tesseract-ocr-eng \
    tesseract-ocr-jpn \
    tesseract-ocr-vie \
  && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /build/target/check-gia-java-1.0.0.jar app.jar
# Anh upload + file H2 (neu dung H2) luu trong /app/data.
# Tren Render goi mien phi, file trong container se mat khi deploy lai / restart,
# nen lich su that phai de trong Postgres (Supabase) — xem HUONG-DAN-DEPLOY-RENDER.md.
VOLUME /app/data
EXPOSE 8080
ENV APP_USERNAME=olivia
ENTRYPOINT ["java", "-jar", "app.jar"]
