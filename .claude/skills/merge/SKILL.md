---
name: merge
description: Review finished work on its issue branch, then take it through PR → CI → squash merge. Only when the user types /merge.
disable-model-invocation: true
---

# Merge (Consult-History)

Run on the work branch `<type>/<n>-<slug>` (`<n>` = issue). On `main` → stop and tell the user.

1. Commit this work's files by path (never `git add -A`). Don't push yet.
2. Run `/code-review high` and `/security-review`. Findings → report them and let the user decide: fix (commit the fix), or proceed.
3. Push. Open the PR (title = commit title, body = PR template with `Closes #<n>`), or reuse the open one
   and update its body (`gh pr edit`). Fill 리뷰 결과 with each finding and what the user decided (fixed / kept, with reason), or "이상 없음".
4. Once the PR's checks appear, wait for them (`gh pr checks <pr> --watch`). Failed → report and stop.
5. `gh pr merge --squash --delete-branch`, then `git switch main && git pull`.

Never merge with a failing check.
