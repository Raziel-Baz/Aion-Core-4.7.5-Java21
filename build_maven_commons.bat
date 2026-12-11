@ECHO off
CLS
TITLE Aion-Core v4.7.5.x - Compilacion completa (Java 21)

ECHO ========================================================
ECHO [1/4] Instalando AC-Commons en el repositorio local Maven...
ECHO ========================================================
CD /D "%~dp0AC-Commons"
call mvn clean install -DskipTests
if errorlevel 1 goto :ERROR

ECHO.
ECHO ========================================================
ECHO [2/4] Compilando y empaquetando AC-Login...
ECHO ========================================================
CD /D "%~dp0AC-Login"
call mvn clean package -DskipTests
if errorlevel 1 goto :ERROR

ECHO.
ECHO ========================================================
ECHO [3/4] Compilando y empaquetando AC-Chat...
ECHO ========================================================
CD /D "%~dp0AC-Chat"
call mvn clean package -DskipTests
if errorlevel 1 goto :ERROR

ECHO.
ECHO ========================================================
ECHO [4/4] Compilando y empaquetando AC-Game...
ECHO ========================================================
CD /D "%~dp0AC-Game"
call mvn clean package -DskipTests
if errorlevel 1 goto :ERROR

ECHO.
ECHO ========================================================
ECHO COMPILACION COMPLETA EXITOSA (4/4 MODULOS)
ECHO ========================================================
CD /D "%~dp0"
pause
exit /b 0

:ERROR
ECHO.
ECHO [ERROR] La compilacion fallo en el paso actual. Revisa el mensaje anterior.
CD /D "%~dp0"
pause
exit /b 1
