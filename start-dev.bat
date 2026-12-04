@echo off
chcp 65001 > nul
rem Starts the development setup: Spring Boot (8080), ML service (8000), React + Vite (3000).
rem Each part opens in its own window; close a window to stop that part.
cd /d "%~dp0"

echo  Запуск среды разработки (Spring Boot + ML + React)


echo Запуск бэкенда Spring Boot...
start "Spring Boot Backend" cmd /k "cd /d "%~dp0backend" && mvnw.cmd spring-boot:run"

if exist "ml\.venv\Scripts\python.exe" (
    echo Запуск ML-сервиса...
    start "ML Service" cmd /k "cd /d "%~dp0ml" && .venv\Scripts\python.exe -m uvicorn service.main:app --port 8000"
) else (
    echo ML-сервис пропущен: нет ml\.venv. Приложение работает и без него, но фото не распознаются.
)

if not exist "frontend\node_modules" (
    echo Первая установка пакетов фронтенда...
    pushd frontend
    call npm install
    popd
)

rem Give the backend a few seconds before the frontend starts sending requests
timeout /t 5 /nobreak > nul

echo Запуск фронтенда React + Vite...
start "React Vite Frontend" cmd /k "cd /d "%~dp0frontend" && npm run dev"

echo  Сервисы запускаются в отдельных окнах.
echo  Откройте http://localhost:3000
pause
