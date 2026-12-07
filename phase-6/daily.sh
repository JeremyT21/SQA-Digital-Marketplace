#!/usr/bin/env bash
set -eu
if [ "$#" -ne 3 ]
then
    echo "Usage: bash daily.sh START_DIRECTORY SESSION_DIRECTORY NEW_OUTPUT_DIRECTORY" >&2
    exit 1
fi

starting_directory="$1"
session_directory="$2"
output_directory="$3"
project_directory="$(cd -- "$(dirname -- "$0")" && pwd)"
frontend="$project_directory/frontend/phase2/frontend"
if [ -x "$frontend.exe" ]
then
    frontend="$frontend.exe"
fi

#read sessions in name order
export LC_ALL=C
shopt -s nullglob
session_inputs=("$session_directory"/*.inp)
if [ "${#session_inputs[@]}" -lt 2 ]
then
    echo "Supply at least two session inputs ending in .inp" >&2
    exit 1
fi
#check the starting files
for state_file in users.txt games.txt collection.txt
do
    if [ ! -f "$starting_directory/$state_file" ]
    then
        echo "Missing starting file: $starting_directory/$state_file" >&2
        exit 1
    fi
done

mkdir -- "$output_directory"
mkdir -- "$output_directory/session-results"
merged_file="$output_directory/merged.atf"
: > "$merged_file"
#run each session
for session_input in "${session_inputs[@]}"
do
    session_name="$(basename -- "$session_input" .inp)"
    transaction_file="$output_directory/session-results/$session_name.atf"
    "$frontend" "$starting_directory/users.txt" "$starting_directory/games.txt" \
        "$starting_directory/collection.txt" "$transaction_file" < "$session_input" \
        > "$output_directory/session-results/$session_name.log" 2>&1
    if [ ! -s "$transaction_file" ] || ! grep -q '^00 ' "$transaction_file"
    then
        echo "Session did not write a logout record: $session_input" >&2
        exit 1
    fi
    #add the session transactions to the daily file
    cat -- "$transaction_file" >> "$merged_file"
done

#copy the starting files before updating them
cp -- "$starting_directory/users.txt" "$starting_directory/games.txt" \
    "$starting_directory/collection.txt" "$output_directory/"
if ! java -cp "$project_directory/build/backend" Main "$output_directory/users.txt" \
    "$output_directory/games.txt" "$output_directory/collection.txt" "$merged_file" \
    > "$output_directory/backend.log" 2>&1
then
    cat -- "$output_directory/backend.log" >&2
    exit 1
fi
