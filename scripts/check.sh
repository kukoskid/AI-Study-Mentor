#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
export APP_AUTH_PER_MINUTE=1000
export SPRING_DATASOURCE_PASSWORD=$(openssl rand -hex 24) SPRING_DATASOURCE_USERNAME=postgres JWT_SECRET=$(openssl rand -base64 32) OPENAI_API_KEY='' APP_MAINTENANCE_REINDEX_EMBEDDINGS=false
export POSTGRES_PASSWORD="$SPRING_DATASOURCE_PASSWORD"
db=$(docker run --rm -d -p 127.0.0.1::5432 -e POSTGRES_PASSWORD pgvector/pgvector:pg17)
cleanup() {
    for pid in "${api:-}" "${stub:-}"; do
        if [ -n "$pid" ]; then
            kill "$pid" 2>/dev/null || true
            wait "$pid" 2>/dev/null || true
        fi
    done
    docker stop "$db" >/dev/null
}
trap cleanup EXIT
address=$(docker port "$db" 5432/tcp)
[[ "$address" =~ ^127\.0\.0\.1:[0-9]+$ ]]
export SPRING_DATASOURCE_URL="jdbc:postgresql://$address/postgres"
export SPRING_FLYWAY_URL="$SPRING_DATASOURCE_URL"
export SPRING_FLYWAY_USER=postgres SPRING_FLYWAY_PASSWORD="$SPRING_DATASOURCE_PASSWORD"
for i in {1..60}; do
    docker exec "$db" pg_isready -h 127.0.0.1 -U postgres >/dev/null && break
    sleep 1
done
docker exec "$db" pg_isready -h 127.0.0.1 -U postgres >/dev/null
if [ "${1:-}" = live ]; then
    export OLLAMA_BASE_URL=http://127.0.0.1:11434
else
    portfile=$(mktemp)
    node scripts/model-stub.mjs > "$portfile" &
    stub=$!
    for i in {1..50}; do
        test -s "$portfile" && break
        sleep 0.1
    done
    test -s "$portfile"
    export OLLAMA_BASE_URL="http://127.0.0.1:$(cat "$portfile")"
fi
cd backend
if [ "${1:-}" != browser ] && [ "${1:-}" != live ]; then
    ./mvnw test
    exit
fi
unset APP_AUTH_PER_MINUTE
./mvnw -DskipTests package
log=$(mktemp)
java -jar target/backend-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1 --server.port=0 > "$log" 2>&1 &
api=$!
for i in {1..90}; do
    grep -q 'Tomcat started on port' "$log" && break
    kill -0 "$api" || { tail -20 "$log"; exit 1; }
    sleep 1
done
port=$(sed -nE 's/.*Tomcat started on port ([0-9]+).*/\1/p' "$log" | tail -1)
test -n "$port"
cd ../frontend
if [ "${1:-}" = live ]; then
    ISOLATED_PORT="$port" node tests/live-rag.mjs
else
    E2E_API="http://127.0.0.1:$port" npm run e2e
fi
