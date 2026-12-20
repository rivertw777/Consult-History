COMPOSE := docker compose -f docker/compose.yaml

.PHONY: start stop reset backend

start:
	$(COMPOSE) up -d --build --wait

stop:
	$(COMPOSE) down

# 백엔드만 테스트·빌드 후 재시작
backend:
	$(COMPOSE) up -d --build --wait backend

# DB 데이터까지 삭제하고 다시 시작
reset:
	$(COMPOSE) down -v
	$(MAKE) start