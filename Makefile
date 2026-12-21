COMPOSE := docker compose -f docker/compose.yaml

.PHONY: test-backend start stop build-backend reset-db

test-backend:
	backend/gradlew -p backend test

start: test-backend
	$(COMPOSE) up -d --build --wait

stop:
	$(COMPOSE) down

build-backend: test-backend
	$(COMPOSE) up -d --build --wait backend

reset-db:
	$(COMPOSE) down -v
	$(MAKE) start
