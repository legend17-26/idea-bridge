.PHONY: backend backend-test frontend frontend-install frontend-build health db-check

backend:
	cd backend && mvn spring-boot:run

backend-test:
	cd backend && mvn clean test

frontend-install:
	cd frontend && npm install

frontend:
	cd frontend && npm run dev

frontend-build:
	cd frontend && npm run build

health:
	curl -i http://localhost:8080/api/health

db-check:
	MYSQL_PWD="$$DB_PASSWORD" mysql -h "$${DB_HOST:-mysql}" -P "$${DB_PORT:-3306}" -u "$${DB_USERNAME:-ideabridge_user}" -e "SELECT DATABASE() AS active_db, VERSION() AS mysql_version;" "$${DB_NAME:-ideabridge_db}"
