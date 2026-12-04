@echo off
setlocal
cd /d "%~dp0"
set "MODE=%~1"
if not defined MODE set "MODE=tout"
if /i not "%MODE%"=="tout" if /i not "%MODE%"=="central" if /i not "%MODE%"=="web" (
  echo Usage : lancer.cmd [tout^|central^|web]
  exit /b 2
)
where javac >nul 2>nul || (echo Installez un JDK 21 avec javac dans le PATH. & exit /b 1)
if not exist "build\%MODE%" mkdir "build\%MODE%"
javac --release 21 -encoding UTF-8 -d "build\%MODE%" -sourcepath src src\fr\campus\Demarrer.java
if errorlevel 1 exit /b 1
java -cp "build\%MODE%" fr.campus.Demarrer %MODE%
exit /b %errorlevel%
