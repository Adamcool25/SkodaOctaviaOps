#!/usr/bin/env bash
# Publish only the validated dashboard folder from the currently pushed main commit.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
python3 scripts/site/build.py --check
git diff --quiet HEAD -- site scripts/site CHANGELOG.md
git fetch origin refs/heads/main:refs/remotes/origin/main refs/heads/gh-pages:refs/remotes/origin/gh-pages
test "$(git rev-parse HEAD)" = "$(git rev-parse origin/main)"
parent=$(git rev-parse origin/gh-pages)
tree=$(git rev-parse HEAD:site)
if [[ "$tree" != "$(git rev-parse "$parent^{tree}")" ]]; then
    revision=$(git commit-tree "$tree" -p "$parent" -m "Update Cockpit dashboard from $(git rev-parse --short HEAD)")
    test -n "$revision"
    git push origin "$revision:refs/heads/gh-pages"
fi
