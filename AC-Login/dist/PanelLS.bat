@ECHO OFF
CHCP 65001 >NUL
CD /D "%~dp0"
COLOR 0C
TITLE Aion-Core LoginServer - Panel (Java 21)

:MENU
CLS
ECHO.
ECHO   *--------------------------------------------------------------------------*
ECHO                       Aion-Core LoginServer - Java 21 LTS
ECHO   *--------------------------------------------------------------------------*
ECHO   ^|                                                                          ^|
ECHO   ^|    1 - Development (128M - 512M, -ea)                    3 - Quit        ^|
ECHO   ^|    2 - Production  (256M - 512M, G1GC)                                   ^|
ECHO   ^|                                                                          ^|
ECHO   *--------------------------------------------------------------------------*
ECHO.
SET "OPTION="
SET /P "OPTION=Type your option and press ENTER: "

IF "%OPTION%"=="1" (
    SET "MODE=DEVELOPMENT"
    SET "JAVA_OPTS=-Xms128m -Xmx512m -ea"
    GOTO LAUNCH
)
IF "%OPTION%"=="2" (
    SET "MODE=PRODUCTION"
    SET "JAVA_OPTS=-Xms256m -Xmx512m"
    GOTO LAUNCH
)
IF "%OPTION%"=="3" (
    SET "MODE=QUIT"
    SET "JAVA_OPTS="
    EXIT /B 0
)
GOTO MENU

:LAUNCH
IF /I "%~1"=="SELECT_ONLY" EXIT /B 0
CALL "%~dp0StartLS.bat"
SET "MODE="
SET "JAVA_OPTS="
EXIT /B %ERRORLEVEL%
