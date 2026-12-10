#!/bin/bash
# Chay web Check Gia Do Cu (can JDK 17+ va Maven)
#   ./run.sh            — chay bang Maven (lan dau tai thu vien, can mang)
#   ./run.sh jar        — build file jar roi chay bang java -jar
set -e
cd "$(dirname "$0")"
export APP_USERNAME="${APP_USERNAME:-olivia}"
if [ -z "$APP_PASSWORD" ]; then
  echo "[CANH BAO] Chua dat APP_PASSWORD — app se tu sinh mat khau tam thoi va in ra log."
  echo "Hay dat: export APP_PASSWORD=mat-khau-manh-cua-ban"
fi
if [ "$1" = "jar" ]; then
  mvn -q clean package -DskipTests
  java -jar target/check-gia-java-1.0.0.jar
else
  mvn spring-boot:run
fi
