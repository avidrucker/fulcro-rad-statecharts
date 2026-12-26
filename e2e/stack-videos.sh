#!/usr/bin/env bash
# Makes one video from two sets of recordings: the current code on top, the same story with the fix below.
# Usage: stack-videos.sh <dir with the "now" recordings> <dir with the "with-fix" recordings> <output.mp4>
# The recordings of a story must have the same file name in both directories. They are shown in the order of their names.
set -euo pipefail
now=$1; fix=$2; out=$3
work=$(mktemp -d)
font=$(fc-list : file | tr -d ' ' | sed 's/:$//' | grep -iE 'dejavusans\.ttf|liberationsans-regular\.ttf' | head -1)
cp "$font" "$work/font.ttf"
len() { ffprobe -v error -show_entries format=duration -of csv=p=0 "$1"; }
bar() { echo "fps=20,tpad=stop_mode=clone:stop_duration=60,pad=iw:ih+50:0:50:color=0x333333,drawtext=fontfile=$work/font.ttf:x=16:y=12:fontsize=26:fontcolor=white:text='$1'"; }
: > "$work/list.txt"
for a in "$now"/*.mp4; do
  name=$(basename "$a"); b="$fix/$name"
  [ -f "$b" ] || { echo "No recording with the fix for $name" >&2; exit 1; }
  seconds=$(python3 -c "print(max($(len "$a"), $(len "$b")) + 1.5)")
  ffmpeg -nostdin -loglevel error -y -i "$a" -i "$b" -filter_complex "[0:v]$(bar 'Now')[a];[1:v]$(bar 'With the fix')[b];[a][b]vstack[v]" \
    -map '[v]' -t "$seconds" -c:v libx264 -pix_fmt yuv420p -crf 25 "$work/$name"
  echo "file '$work/$name'" >> "$work/list.txt"
done
ffmpeg -nostdin -loglevel error -y -f concat -safe 0 -i "$work/list.txt" -c copy -movflags +faststart "$out"
echo "$out: $(len "$out") seconds"
