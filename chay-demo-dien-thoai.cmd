@echo off
rem Bam dup de chay do an va mo duoc tren dien thoai cung mang Wi-Fi (frontend nghe ca mang).
rem Dia chi de go tren dien thoai duoc in o cuoi, dang http://192.168.x.x:5173
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\chay-demo.ps1" -DienThoai %*
echo.
pause
