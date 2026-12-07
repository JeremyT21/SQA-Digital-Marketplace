#!/bin/bash

cd "$(dirname "$0")" || exit 1

INPUT_DIR="tests/inputs"
EXPECTED_DIR="tests/expected"
OUTPUT_ROOT="outputs"

run_dir="${1#phase3/}"
#use the latest run when no folder is given
if [ -z "$run_dir" ]; then
    run_dir=$(ls -d "$OUTPUT_ROOT"/*/ 2>/dev/null | sort | tail -n 1)
    run_dir="${run_dir%/}"
fi
if [ ! -d "$run_dir" ]; then
    echo "No test run found to check. Run ./run_tests.sh first."
    exit 1
fi

report="$run_dir/report.txt"
failures="$run_dir/failures.txt"
: > "$report"
: > "$failures"

#ignore a missing final newline
compare() {
    local expected_file="$1"
    local actual_file="$2"
    diff <(sed -e '$a\' "$expected_file") <(sed -e '$a\' "$actual_file")
}

passed=0
failed=0

for input_file in "$INPUT_DIR"/*.inp; do
    test_name=$(basename "$input_file" .inp)

    [ -e "$run_dir/$test_name.out" ] || continue

    #check transactions and terminal output
    problems=()
    transaction_diff=$(compare "$EXPECTED_DIR/$test_name.etf" "$run_dir/$test_name.atf" 2>&1) \
        || problems+=("transaction file")
    terminal_diff=$(compare "$EXPECTED_DIR/$test_name.out" "$run_dir/$test_name.out" 2>&1) \
        || problems+=("terminal output")

    if [ ${#problems[@]} -eq 0 ]; then
        echo "$test_name: PASS" >> "$report"
        passed=$((passed + 1))
        continue
    fi

    #save details for failed tests
    summary=$(IFS=, ; echo "${problems[*]}" | sed 's/,/, /g')
    echo "$test_name: FAIL ($summary)" | tee -a "$report"
    failed=$((failed + 1))
    {
        echo "==================== $test_name: FAIL ($summary)"
        if [ -n "$transaction_diff" ]; then
            echo "--- transaction file (< expected $EXPECTED_DIR/$test_name.etf, > actual $test_name.atf)"
            echo "$transaction_diff"
        fi
        if [ -n "$terminal_diff" ]; then
            echo "--- terminal output (< expected $EXPECTED_DIR/$test_name.out, > actual $test_name.out)"
            echo "$terminal_diff"
        fi
        echo
    } >> "$failures"
done

echo "Total: $((passed + failed))  Passed: $passed  Failed: $failed" | tee -a "$report"
echo "Report: phase3/$report"
[ "$failed" -eq 0 ] && rm -f "$failures" || echo "Differences: phase3/$failures"

[ "$failed" -eq 0 ]
