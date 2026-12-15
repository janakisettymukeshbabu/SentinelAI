@REM ----------------------------------------------------------------------------
@REM Licensed to the Apache Software Foundation (ASF) under one
@REM or more contributor license agreements.  See the NOTICE file
@REM distributed with this work for additional information
@REM regarding copyright ownership.  The ASF licenses this file
@REM to you under the Apache License, Version 2.0 (the
@REM "License"); you may not use this file except in compliance
@REM with the License.  You may obtain a copy of the License at
@REM
@REM    https://www.apache.org/licenses/LICENSE-2.0
@REM
@REM Unless required by applicable law or agreed to in writing,
@REM software distributed under the License is distributed on an
@REM "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
@REM KIND, either express or implied.  See the License for the
@REM specific language governing permissions and limitations
@REM under the License.
@REM ----------------------------------------------------------------------------

@REM ----------------------------------------------------------------------------
@REM Apache Maven Wrapper startup batch script (Windows)
@REM
@REM Resolves the Maven distribution pinned in
@REM .mvn\wrapper\maven-wrapper.properties, downloading and caching it under
@REM %USERPROFILE%\.m2\wrapper\dists on first run, then delegates to it.
@REM
@REM Optional ENV vars:
@REM   MAVEN_USER_HOME - overrides the .m2 home used for the wrapper cache
@REM   MVNW_REPOURL    - alternate repo base URL for downloading the distribution
@REM   MVNW_VERBOSE    - "true" to print progress
@REM ----------------------------------------------------------------------------

@SETLOCAL ENABLEEXTENSIONS ENABLEDELAYEDEXPANSION
@SET SCRIPT_DIR=%~dp0

IF NOT EXIST "%SCRIPT_DIR%.mvn\wrapper\maven-wrapper.properties" (
  ECHO cannot read %SCRIPT_DIR%.mvn\wrapper\maven-wrapper.properties 1>&2
  EXIT /B 1
)

SET DISTRIBUTION_URL=
FOR /F "usebackq tokens=1,* delims==" %%A IN ("%SCRIPT_DIR%.mvn\wrapper\maven-wrapper.properties") DO (
  IF "%%A"=="distributionUrl" SET DISTRIBUTION_URL=%%B
)

IF "%DISTRIBUTION_URL%"=="" (
  ECHO cannot read distributionUrl property in %SCRIPT_DIR%.mvn\wrapper\maven-wrapper.properties 1>&2
  EXIT /B 1
)

IF NOT "%MVNW_REPOURL%"=="" (
  SET DISTRIBUTION_URL=%MVNW_REPOURL%/org/apache/maven/apache-maven/!DISTRIBUTION_URL:*apache-maven/=!
)

FOR %%F IN ("%DISTRIBUTION_URL%") DO SET DISTRIBUTION_FILE_NAME=%%~nxF
SET DISTRIBUTION_DIR_NAME=%DISTRIBUTION_FILE_NAME:-bin.zip=%
SET DISTRIBUTION_DIR_NAME=%DISTRIBUTION_DIR_NAME:.zip=%

IF "%MAVEN_USER_HOME%"=="" SET MAVEN_USER_HOME=%USERPROFILE%\.m2

REM Hash the distribution URL so the cache layout matches mvnw's POSIX-shell counterpart.
FOR /F %%H IN ('powershell -NoProfile -Command "$u='%DISTRIBUTION_URL%'; $h=0; foreach($c in $u.ToCharArray()){ $h = ([int64]([int64]$h*31 + [int64][char]$c)) -band 0xFFFFFFFF }; '{0:x}' -f $h"') DO SET URL_HASH=%%H

SET MAVEN_HOME=%MAVEN_USER_HOME%\wrapper\dists\%DISTRIBUTION_DIR_NAME%\%URL_HASH%

IF EXIST "%MAVEN_HOME%\bin\mvn.cmd" (
  IF /I "%MVNW_VERBOSE%"=="true" ECHO found existing MAVEN_HOME at %MAVEN_HOME%
  CALL "%MAVEN_HOME%\bin\mvn.cmd" %*
  EXIT /B %ERRORLEVEL%
)

ECHO Couldn't find MAVEN_HOME, downloading and installing it ...
ECHO Downloading from: %DISTRIBUTION_URL%

SET TMP_DOWNLOAD_DIR=%TEMP%\mvnw-%RANDOM%
MKDIR "%TMP_DOWNLOAD_DIR%" 2>NUL
SET ARCHIVE_PATH=%TMP_DOWNLOAD_DIR%\%DISTRIBUTION_FILE_NAME%

powershell -NoProfile -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest -Uri '%DISTRIBUTION_URL%' -OutFile '%ARCHIVE_PATH%' -UseBasicParsing"
IF ERRORLEVEL 1 (
  ECHO Failed to download %DISTRIBUTION_URL% 1>&2
  EXIT /B 1
)

powershell -NoProfile -Command "Expand-Archive -Path '%ARCHIVE_PATH%' -DestinationPath '%TMP_DOWNLOAD_DIR%' -Force"
IF ERRORLEVEL 1 (
  ECHO Failed to extract %ARCHIVE_PATH% 1>&2
  EXIT /B 1
)

MKDIR "%MAVEN_HOME%\.." 2>NUL
MOVE /Y "%TMP_DOWNLOAD_DIR%\%DISTRIBUTION_DIR_NAME%" "%MAVEN_HOME%" >NUL

RMDIR /S /Q "%TMP_DOWNLOAD_DIR%" 2>NUL

CALL "%MAVEN_HOME%\bin\mvn.cmd" %*
EXIT /B %ERRORLEVEL%
