#!/usr/bin/env bash
# Stop hook: block the stop when the offline build or tests fail.
input=$(cat)
[[ $input == *'"stop_hook_active":true'* ]] && exit 0
cd "${CLAUDE_PROJECT_DIR:-.}" || exit 0
[[ -x ./gradlew ]] || exit 0
task=test
[[ -d app ]] && task=assembleDebug
if ! out=$(./gradlew "$task" --offline 2>&1); then
  printf '%s\n' "$out" | tail -50 >&2
  exit 2
fi
