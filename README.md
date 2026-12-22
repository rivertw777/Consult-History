# Consult-History

상담 이력을 기록하고 AI 요약을 제공하는 미니 상담 이력 관리 시스템

## 기술 스택

- Backend: Java 25, Spring Boot 4.2, MyBatis
- DB: PostgreSQL 18 (`pg_bigm`)
- 테스트: JUnit 5, Testcontainers, ArchUnit
- 실행 환경: Docker Compose, GitHub Actions(CI)

## 실행 방법

Docker가 실행 중이어야 합니다.

```bash
make start   # 테스트 후 DB + 백엔드 실행
make stop
```

| 서비스 | 주소 |
|--------|------|
| Backend | http://localhost:8081 |
| API 문서 (Swagger UI) | http://localhost:8081/swagger-ui/index.html |
| PostgreSQL | localhost:5433 (계정은 `docker/.env`) |

## 문서

- [데이터 모델](docs/001-data-model.md)
- 성능 테스트
  - [키셋 페이징](specs/002-consultation-list/perf-test/001-keyset-paging.md)
  - [고객명 검색](specs/002-consultation-list/perf-test/002-customer-name-search.md)
  - [유형·상태 필터](specs/002-consultation-list/perf-test/003-filter.md)
- 기능 스펙
  - [상담 이력 등록](specs/001-consultation-create/spec.md)
  - [상담 이력 목록 조회](specs/002-consultation-list/spec.md)
- [Git 컨벤션](.github/CONTRIBUTING.md)
