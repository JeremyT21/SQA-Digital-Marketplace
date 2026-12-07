#!/bin/bash

cd "$(dirname "$0")" || exit 1

FRONTEND_DIR="../phase2"
FRONTEND="$FRONTEND_DIR/frontend"
INPUT_DIR="tests/inputs"
DEFAULT_DATA_DIR="tests/data"
OUTPUT_ROOT="outputs"
#choose tests by name
name_prefix="$1"

echo "Building the Front End..."
if ! make -s -C "$FRONTEND_DIR"; then
    echo "Build failed, no tests were run."
    exit 1
fi

#save this run in a new folder
run_dir="$OUTPUT_ROOT/$(date +%Y-%m-%d_%H%M%S)"
mkdir -p "$run_dir"

test_count=0
for input_file in "$INPUT_DIR/$name_prefix"*.inp; do
    [ -e "$input_file" ] || { echo "No tests found matching $INPUT_DIR/$name_prefix*.inp"; exit 1; }

    test_name=$(basename "$input_file" .inp)
    command_name=${test_name%_*}

    #choose the starting data
    data_dir="$DEFAULT_DATA_DIR"
    if [ -d "$DEFAULT_DATA_DIR/$command_name" ]; then
        data_dir="$DEFAULT_DATA_DIR/$command_name"
    fi

    actual_transactions="$run_dir/$test_name.atf"
    actual_terminal="$run_dir/$test_name.out"

    echo "running test $test_name"
    "$FRONTEND" "$data_dir/users.txt" "$data_dir/games.txt" "$data_dir/collection.txt" \
        "$actual_transactions" < "$input_file" > "$actual_terminal" 2>&1

    #allow an empty file when the session has no logout
    [ -e "$actual_transactions" ] || : > "$actual_transactions"

    test_count=$((test_count + 1))
done

echo "Ran $test_count tests. Actual outputs saved in phase3/$run_dir/"
echo

#check the test results
./check_outputs.sh "$run_dir"
