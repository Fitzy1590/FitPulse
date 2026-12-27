#!/usr/bin/env bash
# Stop hook: block the stop when the offline debug build fails.
input=$(cat)
[[ $input == *'"stop_hook_active":true'* ]] && exit 0
cd "${CLAUDE_PROJECT_DIR:-.}" || exit 0
[[ -x ./gradlew ]] || exit 0
if ! out=$(./gradlew assembleDebug --offline 2>&1); then
  printf '%s\n' "$out" | tail -50 >&2
  exit 2
fi
