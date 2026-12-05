@echo off
setlocal EnableDelayedExpansion
title Alice Bug Fixer - Build
set "JDK=C:\Program Files\Java\jdk-21.0.12.1\bin"
cd /d "%~dp0"

if not exist "%JDK%\javac.exe" (
    echo [ERRO] JDK nao encontrado em: %JDK%
    if /i not "%1"=="nopause" pause
    exit /b 1
)

echo Compilando...
if exist out rmdir /s /q out
mkdir out
if exist sources.txt del sources.txt
for /r "%~dp0src" %%f in (*.java) do (
    set "p=%%~ff"
    set "p=!p:\=/!"
    >>sources.txt echo "!p!"
)
"%JDK%\javac.exe" --release 21 -encoding UTF-8 -d out @sources.txt
if errorlevel 1 (
    del sources.txt
    echo [ERRO] Falha na compilacao.
    if /i not "%1"=="nopause" pause
    exit /b 1
)
del sources.txt

echo Gerando AliceBugFix.jar...
"%JDK%\jar.exe" --create --file AliceBugFix.jar --main-class nildo.alicefix.App -C out . -C src nildo/alicefix/res
if errorlevel 1 (
    echo [ERRO] Falha ao criar o jar.
    if /i not "%1"=="nopause" pause
    exit /b 1
)
rmdir /s /q out
echo OK! AliceBugFix.jar criado.
if /i not "%1"=="nopause" pause
exit /b 0
