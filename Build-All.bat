@ECHO OFF
SETLOCAL
CHCP 65001 >NUL
CD /D "%~dp0"
COLOR 0B
TITLE Aion-Core - Maven Builder (Java 21)

:MENU
CLS
ECHO.
ECHO   *--------------------------------------------------------------------------*
ECHO                    Aion-Core - Compilador Maven (Java 21 LTS)
ECHO   *--------------------------------------------------------------------------*
ECHO   ^|                                                                          ^|
ECHO   ^|    1 - Compilar TODOS los modulos (Commons install + LS/CS/GS package)   ^|
ECHO   ^|    2 - Solo AC-Commons (clean install)                                   ^|
ECHO   ^|    3 - Solo AC-Login   (clean package)                                   ^|
ECHO   ^|    4 - Solo AC-Chat    (clean package)                                   ^|
ECHO   ^|    5 - Solo AC-Game    (clean package)                                   ^|
ECHO   ^|    6 - Limpiar TODOS los builds (mvn clean en los 4 modulos)             ^|
ECHO   ^|    7 - Salir                                                             ^|
ECHO   ^|                                                                          ^|
ECHO   *--------------------------------------------------------------------------*
ECHO.
SET "OPTION="
SET /P "OPTION=Selecciona una opcion y presiona ENTER: "

IF "%OPTION%"=="1" GOTO BUILD_ALL
IF "%OPTION%"=="2" GOTO BUILD_COMMONS
IF "%OPTION%"=="3" GOTO BUILD_LOGIN
IF "%OPTION%"=="4" GOTO BUILD_CHAT
IF "%OPTION%"=="5" GOTO BUILD_GAME
IF "%OPTION%"=="6" GOTO CLEAN_ALL
IF "%OPTION%"=="7" EXIT /B 0
GOTO MENU

:BUILD_ALL
CLS
ECHO [1/4] Instalando AC-Commons...
CALL mvn -f "%~dp0AC-Commons\pom.xml" clean install -DskipTests
IF ERRORLEVEL 1 GOTO BUILD_ERROR

ECHO.
ECHO [2/4] Empaquetando AC-Login...
CALL mvn -f "%~dp0AC-Login\pom.xml" clean package -DskipTests
IF ERRORLEVEL 1 GOTO BUILD_ERROR

ECHO.
ECHO [3/4] Empaquetando AC-Chat...
CALL mvn -f "%~dp0AC-Chat\pom.xml" clean package -DskipTests
IF ERRORLEVEL 1 GOTO BUILD_ERROR

ECHO.
ECHO [4/4] Empaquetando AC-Game...
CALL mvn -f "%~dp0AC-Game\pom.xml" clean package -DskipTests
IF ERRORLEVEL 1 GOTO BUILD_ERROR

ECHO.
ECHO ========================================================
ECHO  COMPILACION COMPLETA EXITOSA (4/4 MODULOS)
ECHO ========================================================
PAUSE
GOTO MENU

:BUILD_COMMONS
CLS
CALL mvn -f "%~dp0AC-Commons\pom.xml" clean install -DskipTests
IF ERRORLEVEL 1 GOTO BUILD_ERROR
PAUSE
GOTO MENU

:BUILD_LOGIN
CLS
CALL mvn -f "%~dp0AC-Login\pom.xml" clean package -DskipTests
IF ERRORLEVEL 1 GOTO BUILD_ERROR
PAUSE
GOTO MENU

:BUILD_CHAT
CLS
CALL mvn -f "%~dp0AC-Chat\pom.xml" clean package -DskipTests
IF ERRORLEVEL 1 GOTO BUILD_ERROR
PAUSE
GOTO MENU

:BUILD_GAME
CLS
CALL mvn -f "%~dp0AC-Game\pom.xml" clean package -DskipTests
IF ERRORLEVEL 1 GOTO BUILD_ERROR
PAUSE
GOTO MENU

:CLEAN_ALL
CLS
ECHO Limpiando target/ de los 4 modulos...
CALL mvn -f "%~dp0AC-Commons\pom.xml" clean
IF ERRORLEVEL 1 GOTO BUILD_ERROR
CALL mvn -f "%~dp0AC-Login\pom.xml" clean
IF ERRORLEVEL 1 GOTO BUILD_ERROR
CALL mvn -f "%~dp0AC-Chat\pom.xml" clean
IF ERRORLEVEL 1 GOTO BUILD_ERROR
CALL mvn -f "%~dp0AC-Game\pom.xml" clean
IF ERRORLEVEL 1 GOTO BUILD_ERROR
ECHO.
ECHO Limpieza completada en los 4 modulos.
PAUSE
GOTO MENU

:BUILD_ERROR
ECHO.
ECHO [ERROR] La operacion fallo (Exit code: %ERRORLEVEL%). Revisa el log anterior.
PAUSE
GOTO MENU
