# Consult-History

상담 이력을 기록하고 AI 요약을 제공하는 미니 상담 이력 관리 시스템

## 기술 스택

- Backend: Java 25, Spring Boot 4.2, MyBatis
- Frontend: React 19, TypeScript, Vite, TanStack Query, React Router, React Hook Form + Zod, Tailwind CSS
- DB: PostgreSQL 18 (`pg_bigm`)
- 테스트: JUnit 5, Testcontainers, ArchUnit / Vitest, Testing Library, MSW
- 실행 환경: Docker Compose, GitHub Actions(CI)

## 실행 방법

Docker만 있으면 됩니다. Java와 Node.js는 설치하지 않아도 됩니다.

```bash
make start   # DB + 백엔드 + 프론트엔드 빌드 후 실행
make stop
```

`make`가 없으면 아래 명령을 씁니다.

```bash
cp docker/.env.example docker/.env   # 처음 한 번만
docker compose -f docker/compose.yaml up -d --build --wait
docker compose -f docker/compose.yaml down
```

테스트는 따로 실행합니다.

```bash
make test-backend    # JDK 25, Docker 필요
make test-frontend   # Node.js 24 필요
```

| 서비스 | 주소 |
|--------|------|
| 화면 | http://localhost:3001 |
| Backend | http://localhost:8081 |
| API 문서 (Swagger UI) | http://localhost:8081/swagger-ui/index.html |
| PostgreSQL | localhost:5433 (계정은 `docker/.env.example`) |

### 백엔드 없이 화면 보기

브라우저 안의 목 서버(MSW)가 예시 데이터로 응답합니다. 새로고침하면 데이터가 초기화됩니다. Node.js 24가 필요합니다.

```bash
cd frontend
npm ci
npm run dev:mock   # http://localhost:3000
```

## 구현 범위

| 기능 | API | 화면 |
|------|-----|------|
| 상담 이력 등록 | O | O |
| 상담 이력 목록 조회 | O | O |
| 상담 이력 상세 조회 | O | O |
| 상담 이력 수정 | 미구현 | O |
| 통계 요약 | 미구현 | O |
| AI 요약 | 미구현 | O |

API가 없는 화면은 목 서버로 확인할 수 있습니다. 실제 백엔드에 연결하면 통계 화면과 상담 수정, AI 요약에서 오류가 표시됩니다.

## 문서

- [데이터 모델](docs/001-data-model.md)
- 성능 테스트
  - [키셋 페이징](specs/002-consultation-list/perf-test/001-keyset-paging.md)
  - [고객명 검색](specs/002-consultation-list/perf-test/002-customer-name-search.md)
  - [유형·상태 필터](specs/002-consultation-list/perf-test/003-filter.md)
- 기능 스펙
  - [상담 이력 등록](specs/001-consultation-create/spec.md)
  - [상담 이력 목록 조회](specs/002-consultation-list/spec.md)
  - [상담 이력 상세 조회](specs/003-consultation-detail/spec.md)
  - [상담 이력 수정](specs/004-consultation-update/spec.md)
  - [통계 요약](specs/005-consultation-stats/spec.md)
  - [AI 요약](specs/006-consultation-summary/spec.md)
- [Git 컨벤션](.github/CONTRIBUTING.md)
