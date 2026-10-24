#!/usr/bin/env bash
# Fails when a commit in <base>..<head> has no Signed-off-by trailer with its author's email (DCO 1.1).
# Merge commits and commits authored by bots are skipped.
#
# Usage: check-sign-offs.sh <base> <head>
set -euo pipefail

base=$1
head=$2
missing=0

while read -r sha email; do
  case $email in
    *'[bot]@users.noreply.github.com') continue ;;
  esac
  if ! git log -1 --format='%(trailers:key=Signed-off-by,valueonly)' "$sha" | grep -qiF "<$email>"; then
    echo "::error::$(git log -1 --format='%h %s' "$sha"): no Signed-off-by trailer for <$email>"
    missing=1
  fi
done < <(git log --no-merges --format='%H %ae' "$base..$head")

if ((missing)); then
  echo "Sign off each commit with 'git commit -s'. To sign off the commits already on a branch, run"
  echo "'git rebase --signoff main' and force-push. CONTRIBUTING.md explains the Developer Certificate of Origin."
fi
exit "$missing"
