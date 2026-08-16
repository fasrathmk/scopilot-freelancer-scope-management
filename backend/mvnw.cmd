@echo off
@REM Apache Maven Wrapper 3.3.2 — only-script distribution
setlocal
set "MAVEN_PROJECTBASEDIR=%~dp0"
if "%JAVA_HOME%"=="" (
  echo JAVA_HOME is not set. >&2
  exit /b 1
)
set "WRAPPER_PROPERTIES=%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.properties"
set "MAVEN_HOME_NAME=apache-maven-3.9.9"
set "DISTRIBUTION_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip"
for /f "usebackq tokens=1,2 delims==" %%A in ("%WRAPPER_PROPERTIES%") do (
  if "%%A"=="distributionUrl" set "DISTRIBUTION_URL=%%B"
)
if "%USERPROFILE%"=="" set "USERPROFILE=%HOME%"
set "MAVEN_USER_HOME=%USERPROFILE%\.m2"
if not "%MAVEN_USER_HOME%"=="" set "MAVEN_USER_HOME=%MAVEN_USER_HOME%"
set "WRAPPER_HOME=%MAVEN_USER_HOME%\wrapper\dists\%MAVEN_HOME_NAME%"
set "MAVEN_BIN=%WRAPPER_HOME%\%MAVEN_HOME_NAME%\bin\mvn.cmd"
if exist "%MAVEN_BIN%" goto run
echo Downloading Maven 3.9.9 for the wrapper...
mkdir "%WRAPPER_HOME%" 2>nul
powershell -NoProfile -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri '%DISTRIBUTION_URL%' -OutFile '%WRAPPER_HOME%\maven.zip'"
if errorlevel 1 exit /b 1
powershell -NoProfile -Command "Expand-Archive -Path '%WRAPPER_HOME%\maven.zip' -DestinationPath '%WRAPPER_HOME%' -Force"
:run
"%MAVEN_BIN%" %*
exit /b %ERRORLEVEL%
