#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

pids=()
cleanup() {
    trap - INT TERM EXIT
    kill "${pids[@]}" 2>/dev/null || true
    wait 2>/dev/null || true
}
trap cleanup INT TERM EXIT

echo "Запуск бэкенда Spring Boot..."
(cd backend && sh mvnw spring-boot:run) &
pids+=($!)

if [ -x ml/.venv/bin/python ]; then
    echo "Запуск ML-сервиса..."
    (cd ml && .venv/bin/python -m uvicorn service.main:app --port 8000) &
    pids+=($!)
else
    echo "ML-сервис пропущен: нет ml/.venv. Приложение работает и без него, но фото не распознаются."
fi

if [ ! -d frontend/node_modules ]; then
    echo "Первая установка пакетов фронтенда..."
    (cd frontend && npm install)
fi

sleep 5
echo "Запуск фронтенда React + Vite..."
(cd frontend && npm run dev) &
pids+=($!)

echo "Откройте http://localhost:3000 (Ctrl+C — остановить всё)"
wait -n
