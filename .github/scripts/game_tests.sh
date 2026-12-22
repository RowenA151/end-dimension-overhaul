#!/usr/bin/env bash
# Runs the game tests on the headless server: game_tests.sh <gradle arguments>
#
# With REPEAT=true (the merge train and main; not branches, so an author still sees every failure), one to three
# failed tests are run once more on their own. If they pass, the job passes with a warning that names each of them: one
# unlucky test then no longer sends a whole train back, each PR to be tested alone. The warning is a bug report, not an
# all-clear: a test that fails by chance gets fixed by whoever owns it. More failures than that, or a server that
# stopped without naming one, fail at once.
set -uo pipefail
log=${GAMETEST_LOG:-gametest.log}

# A mod-loading error ends the server with exit code 0 (NeoForge 21.1) without running a test, so a pass also needs the
# server's own all-passed line.
run() {
  timeout 12m "${GRADLEW:-./gradlew}" runGameTestServer "$@" 2>&1 | tee "$log" || return 1
  grep -qE 'All [0-9]+ required tests passed' "$log" || { echo '::error::the game-test server ran no tests'; return 1; }
}

run "$@" && exit 0
[ "${REPEAT:-false}" = true ] || exit 1

failures=$(grep -oP 'LogTestReporter\]: \K\S+ failed at .*' "$log" | sort -u -t' ' -k1,1)
names=$(awk '{print $1}' <<<"$failures")
count=$(grep -c . <<<"$names")
said=$(grep -oP 'GameTestServer\]: \K[0-9]+(?= required tests failed)' "$log" | tail -1)
if [ "$count" -lt 1 ] || [ "$count" -gt 3 ] || [ "$count" != "$said" ]; then exit 1; fi

echo "Running once more on their own: $(paste -sd' ' <<<"$names")"
# The shard argument is left out: the names alone pick the tests.
args=()
for a in "$@"; do [[ $a == -PgameTestShard=* ]] || args+=("$a"); done
run "${args[@]}" "-PgameTestOnly=$(paste -sd, <<<"$names")" || exit 1
while read -r line; do
  echo "::warning title=Test that fails by chance::$line"
  echo "- Failed once, passed when repeated alone: \`$line\`" >>"${GITHUB_STEP_SUMMARY:-/dev/null}"
done <<<"$failures"
