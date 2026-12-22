-- :n건의 상담을 만든다. 같은 :n이면 항상 같은 데이터가 나온다
SELECT setseed(0.42);

CREATE TEMP TABLE sample AS
SELECT c, (
    SELECT string_agg((ARRAY[
        '이번 달 요금이 평소보다 많이 청구되었다고 문의함.', '약정 기간과 위약금을 안내함.',
        '통화 품질이 나쁘고 자주 끊긴다고 함.', '기사 방문 일정을 다시 잡아 달라고 요청함.',
        '해지를 원해 절차와 필요한 서류를 설명함.', '지난 상담 이후 처리가 늦어진 점을 사과함.',
        '요금제 변경 가능 여부를 확인하고 비교해 안내함.', '추가 확인 후 다시 연락하기로 함.'
    ])[1 + floor(random() * 8)::int] || ' (접수번호 ' || floor(random() * 1e9)::bigint || ')', ' ')
    -- c를 참조하지 않으면 모든 행이 같은 내용이 된다
    FROM generate_series(1, 6 + c % 45)
) AS content
FROM generate_series(0, 1999) AS c;

INSERT INTO consultation (customer_name, customer_phone, type, content, status, consulted_at)
SELECT
    -- 성은 앞쪽일수록 많이 나온다
    substr('김이박최정강조윤장임한오서신권황안송전홍', 1 + floor(power(random(), 2) * 20)::int, 1)
        || substr('민서지현우준영수진하은도윤채원예성호재', 1 + floor(random() * 19)::int, 1)
        || substr('수준우진영호희연아민서은지현석훈빈윤원', 1 + floor(random() * 19)::int, 1),
    lpad(i::text, 11, '0'),
    (ARRAY['INQUIRY', 'INQUIRY', 'INQUIRY', 'INQUIRY', 'INQUIRY',
           'COMPLAINT', 'COMPLAINT', 'REQUEST', 'REQUEST', 'ETC'])[1 + floor(random() * 10)::int],
    sample.content,
    (ARRAY['COMPLETED', 'COMPLETED', 'COMPLETED', 'COMPLETED', 'COMPLETED',
           'COMPLETED', 'COMPLETED', 'COMPLETED', 'IN_PROGRESS', 'RECEIVED'])[1 + floor(random() * 10)::int],
    date_trunc('minute', timestamptz '2026-01-01 00:00:00+09' + i * (interval '350 days' / :n))
FROM generate_series(1, :n) AS i
JOIN sample ON sample.c = i % 2000;

-- 드문 이름 3건을 앞, 중간, 끝에 하나씩 둔다
UPDATE consultation SET customer_name = '남궁민수' WHERE id IN (:n / 10, :n / 2, :n * 9 / 10);

VACUUM (ANALYZE) consultation;
CHECKPOINT;
