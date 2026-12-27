#!/usr/bin/env bash
# Runs the tests of PRs 32 to 37 on the PR ("with") and on Tony's code ("without"). Writes results/pr-tests.json.
# Needs the PR heads as tonypr/32 ... tonypr/37 and Tony's branch as tony/rad-parity. About 4 minutes.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"; TMP="$(mktemp -d)"; cd "$HERE"
declare -A S=([32]=session_collision_spec [33]=report_cache_expired_spec [34]="form_autocreate_spec form_autocreate_routing_spec" [35]=server_paginated_resume_spec [36]=container_resume_spec [37]=form_saved_trigger_spec)
for n in 32 33 34 35 36 37; do
  git worktree add -q --detach "$TMP/w" "tonypr/$n"
  NS=(); for f in ${S[$n]}; do NS+=("com.fulcrologic.rad.statechart.${f//_/-}"); done
  for v in with without; do
    if [ $v = without ]; then git -C "$TMP/w" checkout -q tony/rad-parity -- src/main; fi
    (cd "$TMP/w" && java -cp "$(clojure -A:dev:tests:demo -Spath)" clojure.main "$HERE/scenarios/run_tests.clj" "$TMP/$n-$v.edn" "${NS[@]}") > "$TMP/$n-$v.log" 2>&1
    echo "PR $n $v: $(grep -a WROTE "$TMP/$n-$v.log")"
  done
  git worktree remove --force "$TMP/w"
done
python3 - "$TMP" "$HERE/results/pr-tests.json" <<'P'
import json, re, sys
out = {}
for n in range(32, 38):
    for v in ('with', 'without'):
        for name, p, f, e in re.findall(r'"__([^"]+)__" \{:pass (\d+), :fail (\d+), :error (\d+)\}', open(f'{sys.argv[1]}/{n}-{v}.edn').read()):
            out.setdefault(str(n), {}).setdefault(name, {})[v] = {'pass': int(p), 'fail': int(f) + int(e)}
json.dump(out, open(sys.argv[2], 'w'), indent=1, sort_keys=True)
P
