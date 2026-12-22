# ../run.sh가 불러 실행한다. 첫 페이지, 중간, 끝에서 같은 위치의 20건을 두 방식으로 조회한다
bench count count.sql
explain count count.sql
bench offset-first offset.sql offset=0
bench keyset-first keyset-first.sql
explain offset-first offset.sql offset=0
explain keyset-first keyset-first.sql
for position in middle:$((N / 2)) last:$((N - 20)); do
    name=${position%%:*} offset=${position#*:}
    IFS='|' read -r at id < <(sql -c "SELECT consulted_at, id FROM consultation ORDER BY consulted_at DESC, id DESC LIMIT 1 OFFSET $((offset - 1))")
    bench "offset-$name" offset.sql "offset=$offset"
    bench "keyset-$name" keyset.sql "consulted_at=$at" "id=$id"
    explain "offset-$name" offset.sql "offset=$offset"
    explain "keyset-$name" keyset.sql "consulted_at=$at" "id=$id"
done
