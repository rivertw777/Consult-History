COMPOSE := docker compose -f docker/compose.yaml

.PHONY: test-backend test-frontend start stop reset-db

test-backend:
	backend/gradlew -p backend test

test-frontend:
	npm --prefix frontend ci
	npm --prefix frontend run lint
	npm --prefix frontend run typecheck
	npm --prefix frontend test

start: docker/.env
	$(COMPOSE) up -d --build --wait

docker/.env:
	cp docker/.env.example docker/.env

stop:
	$(COMPOSE) down

reset-db:
	$(COMPOSE) down -v
	$(MAKE) start
