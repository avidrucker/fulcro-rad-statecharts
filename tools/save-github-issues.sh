#!/usr/bin/env bash
# Saves every issue and PR of a GitHub repo, with all comments and reviews, as readable text and as raw data.
# It only reads from that repo. It needs `gh` (logged in) and `jq`.
#
#   bash save-github-issues.sh OWNER/REPO FOLDER
set -euo pipefail
repo=${1:?"Usage: save-github-issues.sh OWNER/REPO FOLDER"}; out=${2:?"Give a folder to save to"}
for tool in gh jq; do command -v "$tool" >/dev/null || { echo "Please install $tool first."; exit 1; }; done
mkdir -p "$out/raw"
get() { gh api --paginate "repos/$repo/$1" | jq -s 'add // []' > "$out/raw/$2.json"; }

get "issues?state=all&per_page=100" issues          # GitHub lists PRs as issues too
get "issues/comments?per_page=100" comments
get "pulls?state=all&per_page=100" pulls
get "pulls/comments?per_page=100" review-comments   # comments on lines of code
echo '{}' > "$out/raw/reviews.json"
for n in $(jq -r '.[].number' "$out/raw/pulls.json"); do
  gh api --paginate "repos/$repo/pulls/$n/reviews?per_page=100" | jq -s 'add // []' > "$out/raw/one.json"
  jq --arg n "$n" --slurpfile r "$out/raw/one.json" '.[$n] = $r[0]' "$out/raw/reviews.json" > "$out/raw/next.json"
  mv "$out/raw/next.json" "$out/raw/reviews.json"
done
rm -f "$out/raw/one.json" "$out/raw/"issue-*.md

for n in $(jq -r '.[].number' "$out/raw/issues.json"); do
  jq -r --argjson n "$n" --slurpfile c "$out/raw/comments.json" --slurpfile p "$out/raw/pulls.json" \
        --slurpfile rc "$out/raw/review-comments.json" --slurpfile rv "$out/raw/reviews.json" '
    def on($k): (.[$k] // "") | endswith("/\($n)");
    def text: (.body // "") | gsub("\r"; "") | if . == "" then "(no text)" else . end;
    .[] | select(.number == $n)
    | ($p[0] | map(select(.number == $n)) | first) as $pr
    | "# \(if $pr then "PR" else "Issue" end) \($n): \(.title)\n",
      "- State: \(if $pr and $pr.merged_at then "merged \($pr.merged_at)" else .state end)\n- By: \(.user.login), \(.created_at)\n- Labels: \([.labels[].name] | join(", "))",
      (if $pr then "- Branch: \($pr.head.ref) into \($pr.base.ref)" else empty end),
      "\n\(text)\n",
      ( [ ($c[0][]  | select(on("issue_url"))        | {t: .created_at,   h: "Comment by \(.user.login)", b: text}),
          (($rv[0]["\($n)"] // [])[]                 | {t: (.submitted_at // ""), h: "Review by \(.user.login): \(.state)", b: text}),
          ($rc[0][] | select(on("pull_request_url")) | {t: .created_at,   h: "Comment by \(.user.login) on `\(.path)`", b: text}) ]
        | sort_by(.t)[] | "## \(.h), \(.t)\n\n\(.b)\n" )
  ' "$out/raw/issues.json" > "$out/$(printf '%03d' "$n").md"
done
echo "Saved $(jq length "$out/raw/pulls.json") PRs and $(( $(jq length "$out/raw/issues.json") - $(jq length "$out/raw/pulls.json") )) issues in $out"
