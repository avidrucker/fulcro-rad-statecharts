#!/usr/bin/env bash
# Makes one video from the recordings of two or more versions: the same story on each version, one above the other.
# Usage: stack-videos.sh <output.mp4> <label>=<dir with recordings>...
# The recordings of a story must have the same file name in each directory. They are shown in the order of their names.
set -euo pipefail
out=$1; shift
work=$(mktemp -d)
font=$(fc-list : file | tr -d ' ' | sed 's/:$//' | grep -iE 'dejavusans\.ttf|liberationsans-regular\.ttf' | head -1)
cp "$font" "$work/font.ttf"
len() { ffprobe -v error -show_entries format=duration -of csv=p=0 "$1"; }
: > "$work/list.txt"
for first in "${1#*=}"/*.mp4; do
  name=$(basename "$first"); inputs=(); filter=''; joined=''; i=0; longest=0
  for v in "$@"; do
    f="${v#*=}/$name"
    [ -f "$f" ] || { echo "No recording of $name for ${v%%=*}" >&2; exit 1; }
    inputs+=(-i "$f"); longest=$(python3 -c "print(max($longest, $(len "$f") + 1.5))")
    filter+="[$i:v]fps=20,scale=720:-2,tpad=stop_mode=clone:stop_duration=60,pad=iw:ih+44:0:44:color=0x333333,drawtext=fontfile=$work/font.ttf:x=14:y=10:fontsize=24:fontcolor=white:text='${v%%=*}'[v$i];"
    joined+="[v$i]"; i=$((i + 1))
  done
  ffmpeg -nostdin -loglevel error -y "${inputs[@]}" -filter_complex "$filter${joined}vstack=inputs=$i[v]" \
    -map '[v]' -t "$longest" -c:v libx264 -pix_fmt yuv420p -crf 25 "$work/$name"
  echo "file '$work/$name'" >> "$work/list.txt"
done
ffmpeg -nostdin -loglevel error -y -f concat -safe 0 -i "$work/list.txt" -c copy -movflags +faststart "$out"
echo "$out: $(len "$out") seconds"
