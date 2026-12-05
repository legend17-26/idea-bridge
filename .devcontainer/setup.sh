#!/usr/bin/env bash
set -euo pipefail

echo "============================================================"
echo " IdeaBridge — GitHub Codespaces Environment Setup"
echo "============================================================"

echo ""
echo "[1/5] Verifying installed runtimes..."
java -version
mvn -version
echo "Node.js: $(node -v)"
echo "npm: $(npm -v)"
mysql --version

echo ""
echo "[2/5] Checking MySQL 8 service connectivity..."
DB_HOST="${DB_HOST:-mysql}"
DB_PORT="${DB_PORT:-3306}"
DB_NAME="${DB_NAME:-ideabridge_db}"
DB_USERNAME="${DB_USERNAME:-ideabridge_user}"

# If a GitHub Codespaces Secret supplied DB_PASSWORD at runtime, ensure
# the MySQL application user's password matches it without echoing secrets.
if [ -f ".devcontainer/.env" ] && [ -n "${DB_PASSWORD:-}" ]; then
    if [ -r ".devcontainer/.env" ]; then
        ENV_CONTENT=$(cat .devcontainer/.env)
    else
        ENV_CONTENT=$(sudo cat .devcontainer/.env 2>/dev/null || true)
    fi

    ENV_DB_PASSWORD=$(printf '%s\n' "${ENV_CONTENT}" | grep -E '^DB_PASSWORD=' | head -n 1 | cut -d'=' -f2- || true)
    ENV_ROOT_PASSWORD=$(printf '%s\n' "${ENV_CONTENT}" | grep -E '^MYSQL_ROOT_PASSWORD=' | head -n 1 | cut -d'=' -f2- || true)

    if [ -n "${ENV_ROOT_PASSWORD:-}" ] && [ "${DB_PASSWORD}" != "${ENV_DB_PASSWORD}" ]; then
        echo "Synchronizing MySQL application user password with Codespaces secret..."
        ESCAPED_PW=$(printf '%s' "${DB_PASSWORD}" | sed "s/\\\\/\\\\\\\\/g; s/'/''/g")
        MYSQL_PWD="${ENV_ROOT_PASSWORD}" mysql -h "${DB_HOST}" -P "${DB_PORT}" -u root \
            -e "ALTER USER '${DB_USERNAME}'@'%' IDENTIFIED BY '${ESCAPED_PW}'; FLUSH PRIVILEGES;"
    fi
fi

# Verify database connectivity as the application user
for attempt in $(seq 1 15); do
    if MYSQL_PWD="${DB_PASSWORD}" mysql -h "${DB_HOST}" -P "${DB_PORT}" -u "${DB_USERNAME}" \
        -e "SELECT DATABASE() AS active_database, VERSION() AS mysql_version;" "${DB_NAME}" >/dev/null 2>&1; then
        echo "MySQL connection verified: ${DB_USERNAME}@${DB_HOST}:${DB_PORT}/${DB_NAME}"
        break
    fi
    if [ "${attempt}" -eq 15 ]; then
        echo "ERROR: Could not connect to MySQL at ${DB_HOST}:${DB_PORT}/${DB_NAME}" >&2
        exit 1
    fi
    sleep 2
done

echo ""
echo "[3/5] Installing frontend npm dependencies..."
(cd frontend && npm install)

echo ""
echo "[4/5] Pre-fetching backend Maven dependencies..."
(cd backend && mvn dependency:go-offline -B -q || true)

echo ""
echo "[5/5] Setup complete!"
echo ""
echo "Quick start commands:"
echo "  Backend  : cd backend && mvn spring-boot:run"
echo "  Tests    : cd backend && mvn clean test"
echo "  Frontend : cd frontend && npm run dev"
echo "  Health   : curl http://localhost:8080/api/health"
echo "============================================================"
