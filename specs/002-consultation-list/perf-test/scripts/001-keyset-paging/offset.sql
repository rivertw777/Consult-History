SELECT id, customer_name, customer_phone, type, status, consulted_at, created_at, updated_at
FROM consultation
ORDER BY consulted_at DESC, id DESC
LIMIT :size::int OFFSET :offset::bigint;
