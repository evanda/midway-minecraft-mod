@echo off
rem Midway Misc Mods server: bring the mods up to the latest release, then start Minecraft.
rem Settings: edit the three lines below.
cd /d "%~dp0"
set AUTO_UPDATE=yes
set MEMORY=4G
set SERVER_JAR=
if "%SERVER_JAR%"=="" for %%f in (fabric-server*.jar) do set SERVER_JAR=%%f
if "%SERVER_JAR%"=="" (
  echo No Fabric server jar here. Follow step 2 in docs\SERVER.md to download it into this folder.
  pause
  exit /b 1
)
if "%AUTO_UPDATE%"=="yes" powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0update-mods.ps1"
findstr /b /c:"eula=true" eula.txt >nul 2>&1
if errorlevel 1 (
  echo Minecraft's EULA hasn't been accepted on this server.
  echo Read https://aka.ms/MinecraftEULA and, if you agree, put eula=true in eula.txt. Then run this again.
  pause
  exit /b 1
)
java -Xms1G -Xmx%MEMORY% -jar "%SERVER_JAR%" nogui
