#!/usr/bin/env bash
# ==========================================================
#  Puesta en marcha automática - Refugio de animales
#  Uso:  ./iniciar.sh           (conserva los datos)
#        ./iniciar.sh --reset   (borra y recarga los datos iniciales)
# ==========================================================
cd "$(dirname "$0")" || exit 1

URI="mongodb://localhost:27017/?serverSelectionTimeoutMS=2000"
JAR="target/Practica4_NOMBRE-1.0.jar"

fallo() {
    echo "  ✗ $1"
    echo
    echo "La puesta en marcha no se ha completado."
    exit 1
}

mongo_responde() {
    mongosh "$URI" --quiet --eval "db.runCommand({ping:1}).ok" >/dev/null 2>&1
}

echo
echo "[1/5] Comprobando Java..."
command -v java >/dev/null 2>&1 || fallo "No se encuentra Java. Instala un JDK 17 o superior."
echo "  OK"

echo "[2/5] Comprobando MongoDB..."
command -v mongosh >/dev/null 2>&1 || fallo "No se encuentra mongosh. Instala MongoDB Shell."
if ! mongo_responde; then
    echo "  MongoDB no responde. Intentando arrancarlo..."
    if command -v systemctl >/dev/null 2>&1; then
        sudo systemctl start mongod          # Linux
    elif command -v brew >/dev/null 2>&1; then
        brew services start mongodb-community # Mac
    fi
    sleep 3
    mongo_responde || fallo "No se ha podido arrancar MongoDB. Arráncalo a mano."
fi
echo "  OK"

echo "[3/5] Comprobando la base de datos..."
EXISTE=$(mongosh "$URI" --quiet --eval "db.getMongo().getDBNames().includes('refugio')")
if [ "$1" = "--reset" ] || [ "$EXISTE" != "true" ]; then
    echo "  Cargando datos iniciales..."
    mongosh "$URI" --quiet scripts/init_refugio.js || fallo "Error al ejecutar scripts/init_refugio.js"
else
    echo "  La base de datos 'refugio' ya existe: se conservan los datos."
fi

echo "[4/5] Compilando el proyecto..."
chmod +x mvnw 2>/dev/null
./mvnw -q package -DskipTests || fallo "Error al compilar el proyecto."
echo "  OK"

echo "[5/5] Arrancando la aplicación..."
echo
java -jar "$JAR"
