@echo off
rem Bam dup de chay do an (backend 8080 + frontend 5173 + mo trinh duyet).
rem Them tham so neu can: chay-demo.cmd -LamMoiDuLieu -HaiCuaSo   |   chay-demo.cmd -Dung
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\chay-demo.ps1" %*
echo.
pause
