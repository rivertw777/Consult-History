# ../run.sh가 불러 실행한다. even: 접수가 10%씩 고르게 섞임, few: 접수가 5건만 남음
# 접수 상태를 바꾸므로 한 번 실행한 뒤에는 seed부터 다시 한다
INDEX=idx_consultation_status_consulted_at
create_index() {
    sql -c "CREATE INDEX $INDEX ON consultation (status, consulted_at DESC, id DESC)" -c 'VACUUM (ANALYZE) consultation'
}
drop_index() { sql -c "DROP INDEX IF EXISTS $INDEX" -c 'VACUUM (ANALYZE) consultation'; }

# query <이름> <쿼리 파일> [변수=값...]
query() { bench "$@"; explain "$@"; }
measure_even() {
    query "$1-even-COMPLAINT" type.sql type=COMPLAINT
    query "$1-even-COMPLETED" status.sql status=COMPLETED
    query "$1-even-RECEIVED" status.sql status=RECEIVED
    query "$1-even-COMPLAINT-RECEIVED" both.sql type=COMPLAINT status=RECEIVED
}
measure_few() {
    query "$1-few-RECEIVED" status.sql status=RECEIVED
    query "$1-few-COMPLAINT-RECEIVED" both.sql type=COMPLAINT status=RECEIVED
}
measure_write() {
    bench "$1-insert" ../002-customer-name-search/insert.sql
    bench "$1-update" update.sql "n=$N"
    sql -c "DELETE FROM consultation WHERE content = '성능 측정용 상담'"
}

drop_index
measure_even none
measure_write none
create_index
sql -c "SELECT '인덱스 크기 ' || pg_size_pretty(pg_relation_size('$INDEX'))" >> "$OUT-explain.txt"
measure_even index
measure_write index

sql -c "UPDATE consultation SET status = 'COMPLETED' WHERE status = 'RECEIVED' AND id NOT IN (
            SELECT min(id) FROM (SELECT id, ntile(5) OVER (ORDER BY id) AS part
                                 FROM consultation WHERE status = 'RECEIVED') r GROUP BY part)" \
    -c 'VACUUM (ANALYZE) consultation'
measure_few index
drop_index
measure_few none
