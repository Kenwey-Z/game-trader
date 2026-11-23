@echo off
rem Genera la entrega de Game Trader (doble clic). La l¢gica est  en generar-entrega.ps1, que se explica all¡.
rem Opciones que se le pueden pasar: -SinPruebas (para repetirla deprisa) y -SinCatalogo (sin el volcado del cat logo).
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0generar-entrega.ps1" %*
echo.
pause
