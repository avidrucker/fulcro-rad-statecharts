# Runs the stories three ways on each version. Usage: [STORIES="forms reports"] run_all.sh <name=git ref> ...
# Results: proof/results/<name>-<way>.txt for forms, proof/results/<name>-reports-<way>.txt for reports.
set -e; here=$(cd "$(dirname "$0")" && pwd); cd "$here/.."; W=${WORK:-/tmp/proof-work}; mkdir -p $here/results/pictures
for v in "$@"; do n=${v%%=*}; d=$W/$n; rm -rf $d; mkdir -p $d; git archive ${v#*=} | tar x -C $d; python3 $here/overlay.py $d
  for s in ${STORIES:-forms reports}; do
    case $s in forms) clj=without_browser spec=browser r=$n;; reports) clj=reports_without_browser spec=reports r=$n-reports;; esac
    for k in fake real; do (cd $d; clojure -M:dev:tests:demo $here/tests/$clj.clj $k $here/results/$r-$k.txt >$r-$k.log 2>&1) && echo "$r $k done"; done
    SPEC=$spec bash $here/browser.sh $d; cp $d/proof/out/$spec.txt $here/results/$r-browser.txt
    rm -rf $here/results/pictures/$r; mv $d/proof/out/pictures $here/results/pictures/$r
  done
done
