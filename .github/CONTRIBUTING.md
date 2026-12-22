# Git Convention

Issues, branches, commits and PRs all share the same types.

| type | use |
|------|-----|
| `feat` | new feature |
| `fix` | bug fix |
| `refactor` | structural change without behavior change |
| `test` | add or update tests |
| `docs` | documentation |
| `chore` | build, dependencies, config |

## 1. Issue

```
[type] short description
```

Examples:
- `[feat] 상담 이력 등록 API 추가`
- `[fix] 상담 목록 날짜 필터 오류`
- `[refactor] 요약 서비스 예외 처리 정리`

- Create the issue before starting any work
- Put the issue number in the branch name and the PR

## 2. Branch

```
main                         # always deployable
<type>/<issue-number>-<slug> # work branch
```

- slug: lowercase kebab-case (e.g. `feat/12-add-consult-api`)
- No direct push to `main`, PR only

## 3. Commit

```
<type>(<scope>): <subject>
```

| scope | target |
|-------|--------|
| `backend` | backend/* |
| `frontend` | frontend/* |
| `docker` | docker/*, Makefile |

- Scope is optional; omit it for changes spanning several areas or paths not in the table (`docs/*`, `.github/*`, root configs)
- Write the subject in Korean, ending with a noun (e.g. `상담 이력 등록 API 추가`)
- No period at the end, under 50 chars
- Add a body when the reason for the change is not obvious

Examples:
- `feat(backend): 상담 이력 등록 API 추가`
- `fix(frontend): 상담 목록 페이징 오류 수정`
- `docs: Git 컨벤션 문서 추가`

## 4. Pull Request

- Title: same format as the commit message (it becomes the squash commit title)
- Link the issue in the body with `Closes #<issue-number>`
- One PR = one purpose
- Squash merge after CI (`make test-backend`, `make test-frontend`) passes
