#!/usr/bin/env bash
set -eu
if [ "$#" -ne 3 ]
then
    echo "Usage: bash weekly.sh START_DIRECTORY WEEK_SESSIONS_DIRECTORY NEW_OUTPUT_DIRECTORY" >&2
    exit 1
fi

starting_directory="$1"
week_sessions="$2"
output_directory="$3"
project_directory="$(cd -- "$(dirname -- "$0")" && pwd)"
mkdir -- "$output_directory"
#run five days in order
for day_name in day-01 day-02 day-03 day-04 day-05
do
    day_output="$output_directory/$day_name"
    bash "$project_directory/daily.sh" "$starting_directory" "$week_sessions/$day_name" "$day_output"
    #use these results to start the next day
    starting_directory="$day_output"
done
