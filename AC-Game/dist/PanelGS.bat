@ECHO OFF
CHCP 65001 >NUL
CD /D "%~dp0"
COLOR 0C
TITLE Aion-Core GameServer - Panel (Java 21 - ZGC)

:MENU
CLS
ECHO.
ECHO   *--------------------------------------------------------------------------*
ECHO                    Aion-Core GameServer - Java 21 LTS (ZGC)
ECHO   *--------------------------------------------------------------------------*
ECHO   ^|                                                                          ^|
ECHO   ^|    1 - Development   (2G - 4G, -ea, JDWP 127.0.0.1:8998)   4 - Quit      ^|
ECHO   ^|    2 - Production X1 (4G - 4G, ZGC Generational)                         ^|
ECHO   ^|    3 - Production X2 (4G - 6G, ZGC Generational)                         ^|
ECHO   ^|                                                                          ^|
ECHO   *--------------------------------------------------------------------------*
ECHO.
SET "OPTION="
SET /P "OPTION=Type your option and press ENTER: "

IF "%OPTION%"=="1" (
    SET "MODE=DEVELOPMENT"
    SET "JAVA_OPTS=-Xms2G -Xmx4G -ea -agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=127.0.0.1:8998"
    GOTO LAUNCH
)
IF "%OPTION%"=="2" (
    SET "MODE=PRODUCTION X1"
    SET "JAVA_OPTS=-Xms4G -Xmx4G"
    GOTO LAUNCH
)
IF "%OPTION%"=="3" (
    SET "MODE=PRODUCTION X2"
    SET "JAVA_OPTS=-Xms4G -Xmx6G"
    GOTO LAUNCH
)
IF "%OPTION%"=="4" (
    SET "MODE=QUIT"
    SET "JAVA_OPTS="
    EXIT /B 0
)
GOTO MENU

:LAUNCH
IF /I "%~1"=="SELECT_ONLY" EXIT /B 0
CALL "%~dp0StartGS.bat"
SET "MODE="
SET "JAVA_OPTS="
EXIT /B %ERRORLEVEL%
