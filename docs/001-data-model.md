# 데이터 모델

상담 이력과 AI 요약, 요약 작업을 저장하는 테이블 구조를 정리한 문서다.
DDL이 기준이다. DBMS는 PostgreSQL 18이고, DDL은 [`docker/postgres/init.sql`](../docker/postgres/init.sql)에 있다.

---

## 목차

- [ERD](#erd)
- [1. 상담 이력](#1-상담-이력)
  - [1.1. 컬럼](#11-컬럼)
  - [1.2. 코드 값](#12-코드-값)
  - [1.3. 인덱스](#13-인덱스)
- [2. 상담 AI 요약](#2-상담-ai-요약)
  - [2.1. 컬럼](#21-컬럼)
  - [2.2. 코드 값](#22-코드-값)
  - [2.3. 인덱스](#23-인덱스)
- [3. 요약 작업](#3-요약-작업)
  - [3.1. 컬럼](#31-컬럼)
  - [3.2. 코드 값](#32-코드-값)
  - [3.3. 인덱스](#33-인덱스)

---

## ERD

```mermaid
erDiagram
    consultation ||--o{ consultation_summary : "AI 요약"
    consultation ||--o{ summary_job : "요약 작업"

    consultation {
        bigint id PK "상담 ID"
        varchar(50) customer_name "고객명"
        varchar(20) customer_phone "연락처"
        varchar(20) type "상담 유형"
        text content "상담 내용"
        varchar(20) status "처리 상태"
        timestamptz consulted_at "상담 일시"
        timestamptz created_at "등록 일시"
        timestamptz updated_at "수정 일시"
        integer version "수정 버전"
    }

    consultation_summary {
        bigint id PK "요약 ID"
        bigint consultation_id FK "상담 ID"
        text summary "요약"
        varchar(20) category "카테고리"
        varchar(20) sentiment "고객 감정"
        varchar(20) provider "호출 경로"
        varchar(100) model "생성 모델"
        bytea content_hash "상담 내용 해시"
        timestamptz created_at "생성 일시"
    }

    summary_job {
        bigint id PK "작업 ID"
        bigint consultation_id FK "상담 ID"
        varchar(20) status "작업 상태"
        integer attempts "가져간 횟수"
        varchar(30) failure_reason "마지막 실패 원인"
        timestamptz run_after "실행할 수 있는 일시"
        timestamptz started_at "처리 시작 일시"
        timestamptz finished_at "끝난 일시"
        timestamptz created_at "요청 일시"
    }
```

---

## 1. 상담 이력

테이블명은 `consultation`이다. 상담사가 등록한 상담 1건이 한 행이다.

### 1.1. 컬럼

| 컬럼명 | 의미 | 타입 | 키 | NULL 허용 | 기본값 | 설명 |
|---|---|---|---|---|---|---|
| id | 상담 ID | bigint | PK | N | identity | |
| customer_name | 고객명 | varchar(50) | | N | | 공백만 입력 불가 |
| customer_phone | 연락처 | varchar(20) | | N | | 숫자 8~15자리. 하이픈은 애플리케이션에서 제거해 저장 |
| type | 상담 유형 | varchar(20) | | N | | [코드 값](#12-코드-값) |
| content | 상담 내용 | text | | N | | 공백만 입력 불가. 최대 10,000자 |
| status | 처리 상태 | varchar(20) | | N | RECEIVED | [코드 값](#12-코드-값) |
| consulted_at | 상담 일시 | timestamptz | | N | | 실제 상담한 일시. 상담사가 입력하고, 애플리케이션에서 분 단위로 잘라 저장. 2000-01-01 0시(한국 시간) 이후 |
| created_at | 등록 일시 | timestamptz | | N | now() | 시스템에 등록된 일시 |
| updated_at | 수정 일시 | timestamptz | | N | now() | 마지막 수정 일시. 애플리케이션에서 갱신 |
| version | 수정 버전 | integer | | N | 0 | 수정할 때마다 애플리케이션에서 1씩 올려 동시 수정을 감지 |

### 1.2. 코드 값

| 컬럼 | 값 |
|---|---|
| type | INQUIRY(문의), COMPLAINT(불만), REQUEST(요청), ETC(기타) |
| status | RECEIVED(접수), IN_PROGRESS(처리중), COMPLETED(완료) |

### 1.3. 인덱스

| 인덱스 | 컬럼 | 용도 |
|---|---|---|
| consultation_pkey | id | PK. 상세 조회 |
| idx_consultation_consulted_at | consulted_at DESC, id DESC | 목록 상담 일시순 정렬과 키셋 페이징 |
| idx_consultation_created_at | created_at DESC, id DESC | 목록 등록 일시순 정렬과 키셋 페이징, 통계의 기간별 집계 |
| idx_consultation_status_consulted_at | status, consulted_at DESC, id DESC | 처리 상태별 상담 일시순 조회 |
| idx_consultation_status_created_at | status, created_at DESC, id DESC | 처리 상태별 등록 일시순 조회 |
| idx_consultation_customer_name_bigm | lower(customer_name) (GIN, `pg_bigm`) | 고객명 부분 검색. 대소문자 무시 |
| uk_consultation_duplicate | customer_phone, consulted_at, customer_name, type | UNIQUE. 같은 상담의 중복 등록 방지 |

목록은 앞 페이지의 마지막 상담 다음부터 읽는 키셋 방식으로 페이징한다. 정렬 기준 일시가 같은 건이 있으면 페이지를 넘길 때 중복되거나 빠질 수 있어 정렬 조건에 id를 포함했다.

---

## 2. 상담 AI 요약

테이블명은 `consultation_summary`다. 상담 1건에 요약은 없거나 여러 건이다. 요약할 때마다 새 행을 추가하고, `id`가 가장 큰 행이 현재 요약이다. 상담을 삭제하면 요약도 함께 삭제된다.

### 2.1. 컬럼

| 컬럼명 | 의미 | 타입 | 키 | NULL 허용 | 기본값 | 설명 |
|---|---|---|---|---|---|---|
| id | 요약 ID | bigint | PK | N | identity | |
| consultation_id | 상담 ID | bigint | FK | N | | consultation.id 참조. 상담을 삭제하면 함께 삭제 |
| summary | 요약 | text | | N | | 3줄 이내. 공백만 저장 불가. 줄 수는 애플리케이션에서 검증 |
| category | 카테고리 | varchar(20) | | N | | AI가 분류한 값. [코드 값](#22-코드-값) |
| sentiment | 고객 감정 | varchar(20) | | N | | AI가 분류한 값. [코드 값](#22-코드-값) |
| provider | 호출 경로 | varchar(20) | | N | | 요약을 생성할 때 호출한 경로. [코드 값](#22-코드-값) |
| model | 생성 모델 | varchar(100) | | N | | 요약을 생성한 모델명. Mock이면 `mock` |
| content_hash | 상담 내용 해시 | bytea | | N | | 요약에 쓴 상담 내용의 SHA-256 해시(32바이트). 요약한 뒤 상담 내용이 바뀌었는지 확인하는 데 사용 |
| created_at | 생성 일시 | timestamptz | | N | now() | |

### 2.2. 코드 값

| 컬럼 | 값 |
|---|---|
| category | BILLING(요금), QUALITY(품질), CANCELLATION(해지), ETC(기타) |
| sentiment | POSITIVE(긍정), NEUTRAL(중립), NEGATIVE(부정) |
| provider | ANTHROPIC(Anthropic API), MOCK(가짜 요약) |

### 2.3. 인덱스

| 인덱스 | 컬럼 | 용도 |
|---|---|---|
| consultation_summary_pkey | id | PK |
| idx_consultation_summary_latest | consultation_id, id DESC | 상담별 현재 요약 조회, 상담을 삭제할 때 요약 찾기 |

---

## 3. 요약 작업

테이블명은 `summary_job`이다. 요약을 요청할 때마다 한 행을 추가하고, 백엔드의 워커가 가져가 처리한다. 상담 1건에 진행 중인 작업(`PENDING`, `RUNNING`)은 하나뿐이다. 상담을 삭제하면 작업도 함께 삭제된다.

### 3.1. 컬럼

| 컬럼명 | 의미 | 타입 | 키 | NULL 허용 | 기본값 | 설명 |
|---|---|---|---|---|---|---|
| id | 작업 ID | bigint | PK | N | identity | |
| consultation_id | 상담 ID | bigint | FK | N | | consultation.id 참조. 상담을 삭제하면 함께 삭제 |
| status | 작업 상태 | varchar(20) | | N | PENDING | [코드 값](#32-코드-값) |
| attempts | 가져간 횟수 | integer | | N | 0 | 워커가 가져간 횟수. 결과를 저장할 때 아직 자기 작업인지 확인하는 데도 사용 |
| failure_reason | 마지막 실패 원인 | varchar(30) | | Y | | 실패한 적이 없거나 성공했으면 NULL. [코드 값](#32-코드-값) |
| run_after | 실행할 수 있는 일시 | timestamptz | | N | now() | 이 시각이 지나면 실행. 재시도할 때 뒤로 미룸 |
| started_at | 처리 시작 일시 | timestamptz | | Y | | 마지막으로 처리를 시작한 일시. 멈춘 작업을 찾는 데 사용. 시작 전이면 NULL |
| finished_at | 끝난 일시 | timestamptz | | Y | | 성공하거나 실패한 일시. 끝나기 전이면 NULL |
| created_at | 요청 일시 | timestamptz | | N | now() | |

### 3.2. 코드 값

| 컬럼 | 값 |
|---|---|
| status | PENDING(대기), RUNNING(처리 중), SUCCEEDED(성공), FAILED(실패) |
| failure_reason | CONNECTION(연결 오류, 시간 초과), RATE_LIMITED(호출 한도 초과), PROVIDER_ERROR(LLM API 오류), REQUEST_REJECTED(설정이나 요청 오류), UNFINISHED_ANSWER(거절되거나 잘린 답), INVALID_ANSWER(형식이 맞지 않거나 검증 실패), ABANDONED(서버가 거듭 멈춤), UNEXPECTED(예상하지 못한 오류) |

### 3.3. 인덱스

| 인덱스 | 컬럼 | 용도 |
|---|---|---|
| summary_job_pkey | id | PK |
| uk_summary_job_active | consultation_id (진행 중인 행만) | UNIQUE. 상담마다 진행 중인 작업을 하나로 제한 |
| idx_summary_job_runnable | run_after, id (진행 중인 행만) | 워커가 처리할 작업 찾기 |
| idx_summary_job_latest | consultation_id, id DESC | 상담의 최근 작업 조회, 상담을 삭제할 때 작업 찾기 |
