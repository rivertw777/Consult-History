# 데이터 모델

상담 이력과 AI 요약을 저장하는 테이블 구조를 정리한 문서다.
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

---

## ERD

```mermaid
erDiagram
    consultation ||--o| consultation_summary : "AI 요약"

    consultation {
        bigint id PK "NOT NULL, 상담 ID"
        varchar(50) customer_name "NOT NULL, 고객명"
        varchar(20) customer_phone "NOT NULL, 연락처"
        varchar(20) type "NOT NULL, 상담 유형"
        text content "NOT NULL, 상담 내용"
        varchar(20) status "NOT NULL, 처리 상태"
        timestamptz consulted_at "NOT NULL, 상담 일시"
        timestamptz created_at "NOT NULL, 등록 일시"
        timestamptz updated_at "NOT NULL, 수정 일시"
        integer version "NOT NULL, 수정 버전"
    }

    consultation_summary {
        bigint consultation_id PK, FK "NOT NULL, 상담 ID"
        text summary "NOT NULL, 요약"
        varchar(20) category "NOT NULL, 카테고리"
        varchar(20) sentiment "NOT NULL, 고객 감정"
        varchar(100) model "NOT NULL, 생성 모델"
        timestamptz created_at "NOT NULL, 생성 일시"
    }
```

---

## 1. 상담 이력

테이블명은 `consultation`이다. 상담사가 등록한 상담 1건이 한 행이다.

### 1.1. 컬럼

| 컬럼 | 타입 | 기본값 | 설명 |
|---|---|---|---|
| id | bigint | identity | PK |
| customer_name | varchar(50) | | 고객명. 공백만 입력 불가 |
| customer_phone | varchar(20) | | 연락처. 숫자 8~15자리. 하이픈은 애플리케이션에서 제거해 저장 |
| type | varchar(20) | | 상담 유형 |
| content | text | | 상담 내용. 공백만 입력 불가. 최대 10,000자 |
| status | varchar(20) | RECEIVED | 처리 상태 |
| consulted_at | timestamptz | | 실제 상담한 일시. 상담사가 입력하고, 애플리케이션에서 분 단위로 잘라 저장. 2000-01-01 0시(한국 시간) 이후 |
| created_at | timestamptz | now() | 시스템에 등록된 일시 |
| updated_at | timestamptz | now() | 마지막 수정 일시. 애플리케이션에서 갱신 |
| version | integer | 0 | 수정 버전. 수정할 때마다 애플리케이션에서 1씩 올려 동시 수정을 감지 |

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

테이블명은 `consultation_summary`다. 상담 1건에 요약은 없거나 1건이고, 상담을 삭제하면 요약도 함께 삭제된다.

### 2.1. 컬럼

| 컬럼 | 타입 | 기본값 | 설명 |
|---|---|---|---|
| consultation_id | bigint | | PK, FK(consultation.id) |
| summary | text | | 3줄 이내 요약. 줄 수는 애플리케이션에서 검증 |
| category | varchar(20) | | AI가 분류한 카테고리 |
| sentiment | varchar(20) | | 고객 감정 |
| model | varchar(100) | | 요약을 생성한 모델명. Mock이면 `mock` |
| created_at | timestamptz | now() | 생성 일시. 재요약하면 갱신 |

### 2.2. 코드 값

| 컬럼 | 값 |
|---|---|
| category | BILLING(요금), QUALITY(품질), CANCELLATION(해지), ETC(기타) |
| sentiment | POSITIVE(긍정), NEUTRAL(중립), NEGATIVE(부정) |

### 2.3. 인덱스

| 인덱스 | 컬럼 | 용도 |
|---|---|---|
| consultation_summary_pkey | consultation_id | PK. 상담별 요약 조회, 중복 저장 방지 |
