@echo off
REM Chay web Check Gia Do Cu tren Windows (can JDK 17+ va Maven)
REM Lan dau: mvn se tai thu vien ve (can mang). Sau do mo http://localhost:8080
setlocal
if "%APP_USERNAME%"=="" set APP_USERNAME=olivia
if "%APP_PASSWORD%"=="" (
  echo [CANH BAO] Chua dat APP_PASSWORD — app se tu sinh mat khau tam thoi va in ra man hinh.
  echo Hay dat: set APP_PASSWORD=mat-khau-manh-cua-ban
)
call mvn -q spring-boot:run
endlocal
