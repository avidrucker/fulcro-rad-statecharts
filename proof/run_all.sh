# Runs the story three ways on each version. Usage: run_all.sh <name=git ref> ...   Results: proof/results/<name>-<way>.txt
set -e; here=$(cd "$(dirname "$0")" && pwd); cd "$here/.."; W=${WORK:-/tmp/proof-work}; mkdir -p $here/results
for v in "$@"; do n=${v%%=*}; d=$W/$n; rm -rf $d; mkdir -p $d; git archive ${v#*=} | tar x -C $d; python3 $here/overlay.py $d
  for k in fake real; do (cd $d; clojure -M:dev:tests:demo $here/tests/without_browser.clj $k $here/results/$n-$k.txt >$n-$k.log 2>&1) && echo "$n $k done"; done
  bash $here/browser.sh $d; cp $d/proof/out/browser.txt $here/results/$n-browser.txt; rm -rf $here/results/pictures/$n; mkdir -p $here/results/pictures; cp -r $d/proof/out/pictures $here/results/pictures/$n
done
