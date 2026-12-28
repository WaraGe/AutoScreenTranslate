#!/usr/bin/env bash
set -euo pipefail
version=$(jq -r .version distribution/release.json)
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]
apk="AutoScreenTranslate-$version.apk"
sha256sum -c "$apk.sha256"
echo "$(jq -r .sha256 distribution/release.json)  $apk" | sha256sum -c -
[[ "$(gh api "repos/$GITHUB_REPOSITORY/commits/main" --jq .sha)" == "$GITHUB_SHA" ]]
if [[ "$version" == 0.1.0 ]]; then
    # Retire only the two known, debug-signed prototypes. Never touch a replacement.
    for line in 'v0.1.1 8bb1f25cd8e6014d968c15bc52f23aa8162c5d84' 'v0.1.0 20118bea903c083c604f56ce758594c0c58b587e'; do
        read -r tag expected <<< "$line"
        if git show-ref -q --verify "refs/tags/$tag"; then
            [[ "$(git rev-list -n 1 "$tag")" == "$expected" ]] || exit 1
        fi
    done
    for tag in v0.1.1 v0.1.0; do
        if git show-ref -q --verify "refs/tags/$tag"; then
            if gh release view "$tag" >/dev/null; then
                gh release delete "$tag" --yes --cleanup-tag
            else
                gh api -X DELETE "repos/$GITHUB_REPOSITORY/git/refs/tags/$tag"
            fi
        fi
    done
fi
gh release create "v$version" "$apk" "$apk.sha256" --target "$GITHUB_SHA" --latest \
    --title "AutoScreenTranslate v$version" --notes-file distribution/notes.md
mkdir -p download-check
gh release download "v$version" -p "$apk" -D download-check
cmp "$apk" "download-check/$apk"
gh release list --limit 10
