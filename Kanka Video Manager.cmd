@echo off
setlocal
cd /d "%~dp0" || exit /b 1
if exist "start.local.cmd" call ".\start.local.cmd"

if not exist "%JAVA_HOME%\bin\javac.exe" (
    echo Bitte JAVA_HOME auf ein JDK ab Version 17 setzen.
    goto error
)
where mvn.cmd >nul 2>&1 || (
    echo Maven fehlt im PATH.
    goto error
)

echo Kanka Video Manager startet ...
if not exist target mkdir target
call mvn.cmd -q compile org.apache.maven.plugins:maven-dependency-plugin:3.7.0:build-classpath -DincludeScope=runtime -Dmdep.outputFile=target/start.cp >target\start.log 2>&1
if errorlevel 1 (
    type target\start.log
    goto error
)

for /f "usebackq delims=" %%P in ("target\start.cp") do (
    start "" "%JAVA_HOME%\bin\javaw.exe" --enable-native-access=ALL-UNNAMED,javafx.graphics,com.sun.jna --module-path "target\classes;%%P" -m dev.kanka.kankavideomanager/dev.kanka.kankavideomanager.App
    if errorlevel 1 goto error
    exit /b 0
)

:error
echo Start fehlgeschlagen.
pause
exit /b 1
