#!/usr/bin/env bash
# Saves all issues and PRs of Tony's repo, and pushes them to the branch data/tonys-issues of Avi's fork.
# It only reads from Tony's repo. It works in a temporary folder.
set -euo pipefail
fork=avidrucker/fulcro-rad-statecharts
tmp=$(mktemp -d)
gh repo clone "$fork" "$tmp/fork" -- --quiet --depth 1 --branch tools/save-github-issues
bash "$tmp/fork/tools/save-github-issues.sh" fulcrologic/fulcro-rad-statecharts "$tmp/issues"
cd "$tmp/fork"
git checkout --quiet --orphan data/tonys-issues
git rm -rf --quiet .
cp -r "$tmp/issues/." .
git add -A
git commit --quiet -m "Issues and PRs of fulcrologic/fulcro-rad-statecharts, saved on $(date +%F)"
git push --quiet --force origin data/tonys-issues
echo "Done. Pushed to the branch data/tonys-issues."
