# Git 컨벤션

이슈 · 브랜치 · 커밋 · PR 모두 같은 type을 사용한다.

| type | 용도 |
|------|------|
| `feat` | 기능 추가 |
| `fix` | 버그 수정 |
| `refactor` | 동작 변경 없는 구조 개선 |
| `test` | 테스트 추가·수정 |
| `docs` | 문서 |
| `chore` | 빌드, 의존성, 설정 |

## 1. 이슈

```
[type] 간단한 설명
```

예시:
- `[feat] 상담 이력 등록 API 추가`
- `[fix] 상담 목록 날짜 필터 오류`
- `[refactor] 요약 서비스 예외 처리 정리`

- 모든 작업은 이슈를 먼저 만들고 시작한다
- 브랜치 이름과 PR에 이슈 번호를 붙인다

## 2. 브랜치

```
main                         # 항상 배포 가능한 상태
<type>/<issue-number>-<slug> # 작업 브랜치
```

- slug: 소문자 kebab-case (예: `feat/12-add-consult-api`)
- `main`에 직접 push 금지, PR로만 반영

## 3. 커밋

```
<type>(<scope>): <subject>
```

| scope | 대상 |
|-------|------|
| `backend` | backend/* |
| `frontend` | frontend/* |
| `docker` | docker/*, Makefile |

- scope는 선택. 여러 영역에 걸치거나 표에 없는 경로(`docs/*`, `.github/*`, 루트 설정)는 생략
- subject는 한국어 명사형 종결 (예: `상담 이력 등록 API 추가`)
- 마침표 없이 50자 이내
- 변경 이유가 자명하지 않으면 본문 작성

예시:
- `feat(backend): 상담 이력 등록 API 추가`
- `fix(frontend): 상담 목록 페이징 오류 수정`
- `docs: Git 컨벤션 문서 추가`

## 4. Pull Request

- 제목은 커밋 메시지와 같은 형식 (squash 시 그대로 커밋 메시지가 됨)
- 본문에 `Closes #<issue-number>`로 이슈 연결
- PR 하나에 목적 하나
- CI(`make test-backend`) 통과 후 Squash merge
