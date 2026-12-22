\set id random(1, :n)
BEGIN;
UPDATE consultation SET status = 'IN_PROGRESS', updated_at = now() WHERE id = :id;
ROLLBACK;
