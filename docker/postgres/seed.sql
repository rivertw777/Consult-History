-- 테스트와 성능 측정이 init.sql을 함께 쓰므로 로컬용 상담은 이 파일에만 둔다
INSERT INTO consultation (customer_name, customer_phone, type, content, status, consulted_at, created_at, updated_at)
SELECT
    (ARRAY['김민수', '이서연', '박지훈', '최유진', '정하늘', '남궁민', '강도윤', '윤서아', '한지우', '김민지', 'Alex Kim'])[1 + i % 11],
    '010' || lpad((12345678 + i * 7919)::text, 8, '0'),
    sample.type,
    sample.content,
    CASE
        WHEN i > 90 AND i % 3 > 0 THEN 'RECEIVED'
        WHEN i > 70 AND i % 3 = 0 THEN 'IN_PROGRESS'
        ELSE 'COMPLETED'
    END,
    consulted_at,
    created_at,
    created_at
FROM generate_series(1, 100) AS i
JOIN (VALUES
    (0, 'INQUIRY', E'이번 달 요금이 평소보다 많이 청구되었다고 문의함.\n로밍 이용 내역을 확인해 상세 내역을 안내함.\n고객이 청구서를 다시 확인하기로 함.'),
    (1, 'COMPLAINT', E'통화 중 끊김이 자주 발생한다고 불만을 제기함.\n기지국 점검 일정을 확인한 뒤 다시 연락하기로 함.'),
    (2, 'REQUEST', E'약정 만료 전 해지를 요청함.\n위약금과 해지 절차, 필요한 서류를 안내함.'),
    (3, 'INQUIRY', E'데이터 무제한 요금제로 변경할 수 있는지 문의함.\n요금제별 차이를 비교해 안내하고, 다음 달부터 적용하기로 함.'),
    (4, 'COMPLAINT', E'인터넷 속도가 가입한 상품보다 느리다고 항의함.\n원격 점검으로는 해결되지 않아 기사 방문을 예약함.'),
    (5, 'REQUEST', E'설치 기사 방문 일정을 주말로 바꿔 달라고 요청함.\n토요일 오전으로 변경하고 문자로 안내함.'),
    (6, 'ETC', '가까운 매장 위치와 영업시간을 물어 안내함.')
) AS sample (no, type, content) ON sample.no = i % 7
-- 네 건에 한 건은 늦게 등록해 상담 일시순과 등록 일시순이 다르게 나온다
CROSS JOIN LATERAL (
    SELECT date_trunc('minute', now()) - interval '40 minutes' - (100 - i) * interval '5 hours 17 minutes'
) AS consulted (consulted_at)
CROSS JOIN LATERAL (
    SELECT consulted_at + interval '10 minutes' + (i % 4 = 1)::int * interval '10 hours'
) AS created (created_at)
ORDER BY created_at;
