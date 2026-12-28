# Usage: browser.sh <dir with the version and the overlay>. Starts the demo on 3000 and the database reader on 3001.
set -e; here=$(cd "$(dirname "$0")" && pwd); cd "$1"
# A server left over from another version would be tested in place of this one.
for p in 3000 3001; do if (exec 3<>/dev/tcp/127.0.0.1/$p) 2>/dev/null; then echo "STOP: port $p is in use"; exit 1; fi; done
mkdir -p proof; cp -r $here/tests $here/stories.json $here/reports.json $here/package.json $here/pnpm-lock.yaml $here/pnpm-workspace.yaml $here/playwright.config.js proof/
pnpm install --frozen-lockfile >pnpm.log 2>&1 || { tail -3 pnpm.log; exit 1; }
pnpm exec shadow-cljs compile main 2>&1 | grep -E "Build completed|WARNING|rror" || true
(cd proof; pnpm install --frozen-lockfile >pnpm.log 2>&1) || { tail -3 proof/pnpm.log; exit 1; }
clojure -M:dev:demo -e "(require 'development 'com.example.proof-db) (development/go) (com.example.proof-db/serve! 3001) @(promise)" > server.log 2>&1 & pid=$!
trap "pkill -P $pid || true; kill $pid 2>/dev/null || true; wait $pid 2>/dev/null || true" EXIT
for i in $(seq 1 90); do curl -sf --noproxy '*' -d "" http://127.0.0.1:3001/dir >/dev/null && break; sleep 1; done
[ "$(curl -s --noproxy '*' -d '' http://127.0.0.1:3001/dir)" = "$(python3 -c 'import json,os;print(json.dumps(os.getcwd()).replace("/","\\/"),end="")')" ] || { echo "STOP: the server does not run this version"; exit 1; }
cd proof; NO_PROXY=localhost,127.0.0.1 pnpm exec playwright test ${SPEC:-browser}.spec.js
