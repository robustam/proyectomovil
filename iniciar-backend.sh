#!/usr/bin/env bash
# Red Patrimonial · Levanta los 5 microservicios SIN Docker (Linux / macOS).
# Requisitos: JDK 17+ y MySQL 8 corriendo en localhost:3306 (ver README).
# Uso:  ./iniciar-backend.sh          (compila y levanta todo)
#       Ctrl+C                        (detiene los 5 servicios)
# Los registros de cada servicio quedan en la carpeta logs/.
set -e
cd "$(dirname "$0")"

SERVICIOS="ms-usuarios ms-nodos ms-eventos ms-rutas ms-avisos"

echo "==> Compilando los microservicios (sin pruebas)..."
chmod +x gradlew
./gradlew bootJar -x test --quiet

mkdir -p logs
PIDS=""
detener() {
  echo
  echo "==> Deteniendo servicios..."
  for p in $PIDS; do kill "$p" 2>/dev/null || true; done
  wait 2>/dev/null || true
  exit 0
}
trap detener INT TERM

for s in $SERVICIOS; do
  java -jar "$s/build/libs/$s.jar" > "logs/$s.log" 2>&1 &
  PIDS="$PIDS $!"
  echo "    $s iniciado (registro: logs/$s.log)"
done

echo
echo "==> Listo. Swagger: http://localhost:8081/swagger-ui.html ... http://localhost:8085/swagger-ui.html"
echo "    (los servicios tardan unos segundos en quedar disponibles)"
echo "    Presiona Ctrl+C para detener todo."
wait
