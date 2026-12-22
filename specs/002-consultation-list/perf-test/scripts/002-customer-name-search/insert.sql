\set phone random(100000000000, 999999999999)
\set at random(1, 500000)
INSERT INTO consultation (customer_name, customer_phone, type, content, status, consulted_at)
VALUES ('김민수', :phone::bigint::text, 'INQUIRY', '성능 측정용 상담', 'RECEIVED', timestamptz '2025-01-01' + :at::int * interval '1 minute')
ON CONFLICT ON CONSTRAINT uk_consultation_duplicate DO NOTHING;
