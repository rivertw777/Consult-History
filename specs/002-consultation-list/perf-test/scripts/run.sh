#!/bin/bash
# 측정용 DB(consult_perf)에서 쿼리 성능을 잰다. 앱이 쓰는 DB는 건드리지 않는다.
#   run.sh seed <건수>     측정용 DB를 새로 만들고 상담을 넣는다
#   run.sh run <테스트>    <테스트>/run.sh를 실행하고 <테스트>/results/에 저장한다
#   run.sh drop            측정용 DB를 지운다
set -euo pipefail
cd "$(dirname "$0")"

DB=consult_perf
SECONDS_PER_RUN=${SECONDS_PER_RUN:-1}
compose() { docker compose -f ../../../../docker/compose.yaml exec -T db "$@"; }
sql() { compose psql -U consult -d "$DB" -v ON_ERROR_STOP=1 -qAt "$@"; }

# LIMIT까지 변수로 넘겨야 앱과 같은 실행 계획이 나온다
# bench <이름> <쿼리 파일> [변수=값...]: 워밍업 후 3회 재어 평균 지연 시간(ms) 3개와 중앙값을 남긴다
bench() {
    local name=$1 file=$2 args=(-D size=20) runs=(); shift 2
    for v in "$@"; do args+=(-D "$v"); done
    for i in 0 1 2 3; do
        local ms
        ms=$(compose pgbench -U consult -n -M prepared -T "$SECONDS_PER_RUN" "${args[@]}" -f - "$DB" \
            < "$TEST/$file" 2>&1 | awk '/latency average/ {print $4}')
        [ -n "$ms" ] || { echo "측정 실패: $name" >&2; exit 1; }
        [ "$i" = 0 ] || runs+=("$ms")
    done
    local median
    median=$(printf '%s\n' "${runs[@]}" | sort -n | sed -n 2p)
    printf '%s\t%s\t%s\t%s\t%s\n' "$name" "${runs[@]}" "$median" | tee -a "$OUT.tsv"
}

# explain <이름> <쿼리 파일> [변수=값...]: 실행 계획과 읽은 블록 수를 남긴다
explain() {
    local name=$1 file=$2 args=(-v "size='20'"); shift 2
    for v in "$@"; do args+=(-v "${v%%=*}='${v#*=}'"); done
    { echo "== $name"; { echo 'EXPLAIN (ANALYZE, BUFFERS, COSTS OFF, TIMING OFF)'; cat "$TEST/$file"; } \
        | sql "${args[@]}"; echo; } >> "$OUT-explain.txt"
}

case ${1:-} in
    seed)
        compose dropdb -U consult --if-exists --force "$DB"
        compose createdb -U consult "$DB"
        sql < ../../../../docker/postgres/init.sql
        sql -v n="${2:?건수를 적는다}" < seed.sql > /dev/null
        sql -c "SELECT count(*) || '건, ' || pg_size_pretty(pg_table_size('consultation')) FROM consultation" ;;
    run)
        TEST=${2:?테스트 폴더를 적는다}; TEST=${TEST%/}
        N=$(sql -c 'SELECT count(*) FROM consultation')
        mkdir -p "$TEST/results"
        OUT=$TEST/results/$N
        printf 'case\trun1\trun2\trun3\tmedian_ms\n' > "$OUT.tsv"; : > "$OUT-explain.txt"
        source "$TEST/run.sh" ;;
    drop) compose dropdb -U consult --if-exists --force "$DB" ;;
    *) sed -n '2,5p' run.sh; exit 1 ;;
esac
