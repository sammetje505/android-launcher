@echo off
set GRADLE_HOME=%GRADLE_HOME%
if "%GRADLE_HOME%"=="" set GRADLE_HOME=%USERPROFILE%\.gradle\wrapper\dists\gradle-8.5-bin
for /d %%i in (%GRADLE_HOME%\*) do set GRADLE_HOME=%%i
if not exist "%GRADLE_HOME%\bin\gradle.bat" (
    echo Gradle not found. Please install Gradle 8.5 or run with ./gradlew on Unix
    exit /b 1
)
"%GRADLE_HOME%\bin\gradle.bat" %*