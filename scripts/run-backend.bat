@echo off
setlocal

REM Start the KaamSetu backend using the local Spring profile.
pushd "%~dp0..\backend"

if not exist "src\main\resources\application-local.yml" (
  if "%DB_URL%"=="" (
    echo [WARN] backend\src\main\resources\application-local.yml not found and DB_URL is not set.
    echo Copy application-local.example.yml to application-local.yml first.
  )
)

call mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
set EXIT_CODE=%ERRORLEVEL%

popd
exit /b %EXIT_CODE%
