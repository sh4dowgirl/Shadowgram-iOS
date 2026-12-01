#!/usr/bin/env bash
# Publishes a build log so it can be read without the Actions log viewer:
#  * mirrors the interesting lines into check-run annotations;
#  * commits the tail of the log to the current branch as .ci/<name>.log
#    (commit message carries [skip ci], so this never loops).
set -uo pipefail

LOG="${1:-}"
NAME="${2:-build}"
BRANCH="${GITHUB_REF_NAME:-}"

if [ ! -s "$LOG" ]; then
  echo "publish-log: no log at '$LOG'"
  exit 0
fi

CLEAN="/tmp/ci-$NAME.log"
sed -e 's/\x1b\[[0-9;]*[A-Za-z]//g' "$LOG" | tail -c 400000 > "$CLEAN"

echo "=== interesting lines ==="
grep -aE '^e: |^w: |error:|Error:|FAILURE:|What went wrong|Execution failed|Caused by:|> Task .*FAILED|CMake Error|ninja: error|configure script has failed' "$CLEAN" \
  | awk '!seen[$0]++' | head -40 | tee /tmp/ci-lines.txt
while IFS= read -r line; do
  echo "::error::$line"
done < /tmp/ci-lines.txt

mkdir -p .ci
cp "$CLEAN" ".ci/$NAME.log"

git config user.name "ci-bot"
git config user.email "ci-bot@users.noreply.github.com"
git add -f ".ci/$NAME.log"
if ! git commit -q -m "ci: $NAME log [skip ci]"; then
  echo "publish-log: nothing to commit"
  exit 0
fi

if [ -z "$BRANCH" ]; then
  echo "publish-log: no branch to push to"
  exit 0
fi

for attempt in 1 2 3; do
  if git push origin "HEAD:$BRANCH"; then
    echo "publish-log: pushed .ci/$NAME.log to $BRANCH"
    exit 0
  fi
  echo "publish-log: push $attempt failed, rebasing"
  git pull --rebase -q origin "$BRANCH" || true
  sleep 5
done
echo "publish-log: could not push the log"
exit 0
