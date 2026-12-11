@ECHO OFF
SETLOCAL
CHCP 65001 >NUL
CD /D "%~dp0"
COLOR 0C
TITLE Aion-Core GameServer (Java 21 - ZGC)

IF "%MODE%"=="" (
    CALL "%~dp0PanelGS.bat" SELECT_ONLY
)
IF /I "%MODE%"=="QUIT" EXIT /B 0
IF "%MODE%"=="" EXIT /B 0

SET "COMMON_OPTS=-Dfile.encoding=UTF-8 -XX:+UseZGC -XX:+ZGenerational -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=./log/ --add-opens java.base/java.lang=ALL-UNNAMED --add-opens java.base/java.util=ALL-UNNAMED --add-opens java.base/java.nio=ALL-UNNAMED --add-opens java.base/sun.nio.ch=ALL-UNNAMED -javaagent:./libs/ac-commons-1.3.jar"

:START
CLS
ECHO Starting Aion-Core GameServer in %MODE% mode...
java %COMMON_OPTS% %JAVA_OPTS% -cp "./libs/*" com.aionemu.gameserver.GameServer
SET "EXIT_CODE=%ERRORLEVEL%"

IF "%EXIT_CODE%"=="2" (
    ECHO.
    ECHO GameServer requested restart. Restarting in 3 seconds...
    TIMEOUT /T 3 /NOBREAK >NUL
    GOTO START
)
IF "%EXIT_CODE%"=="0" GOTO END

:ERROR
ECHO.
ECHO GameServer has terminated abnormally! (Exit code: %EXIT_CODE%)
ECHO.
PAUSE
EXIT /B %EXIT_CODE%

:END
ECHO.
ECHO GameServer is terminated cleanly.
ECHO.
PAUSE
EXIT /B 0
