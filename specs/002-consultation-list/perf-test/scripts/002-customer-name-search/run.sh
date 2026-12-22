# ../run.sh가 불러 실행한다. none: 인덱스 없음, trgm: pg_trgm, bigm: pg_bigm(현재 ConsultationMapper.xml)
INDEX=idx_consultation_customer_name_bigm
definition=$(sql -c "SELECT pg_get_indexdef('$INDEX'::regclass)")
sql -c "SELECT '일치 건수 ' || k || ' ' || (SELECT count(*) FROM consultation WHERE customer_name ILIKE '%' || k || '%')
        FROM unnest(ARRAY['김', '민수', '김민수', '남궁', '남궁민수', '없는', '없는이름']) k" >> "$OUT-explain.txt"

# measure <상태> <쿼리 파일>
measure() {
    for keyword in 김 민수 김민수 남궁 남궁민수 없는 없는이름; do
        bench "$1-$keyword" "$2" "keyword=$keyword"
        explain "$1-$keyword" "$2" "keyword=$keyword"
    done
    bench "$1-insert" insert.sql
    sql -c "DELETE FROM consultation WHERE content = '성능 측정용 상담'"
}
index_size() { sql -c "SELECT '인덱스 크기 $1 ' || pg_size_pretty(pg_relation_size('$1'))" >> "$OUT-explain.txt"; }

sql -c "DROP INDEX $INDEX" -c 'VACUUM (ANALYZE) consultation'
measure none search-ilike.sql

sql -c 'CREATE EXTENSION IF NOT EXISTS pg_trgm' \
    -c 'CREATE INDEX trgm ON consultation USING gin (customer_name gin_trgm_ops)' -c 'VACUUM (ANALYZE) consultation'
index_size trgm
measure trgm search-ilike.sql

sql -c 'DROP INDEX trgm' -c "$definition" -c 'VACUUM (ANALYZE) consultation'
index_size $INDEX
measure bigm search.sql
