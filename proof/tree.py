"""The decision tree: from one answer to the next step. `python3 proof/tree.py` prints it as a Mermaid drawing.

The drawing and the scripts use the same TREE, so they can't differ."""
import json
from pathlib import Path
LIMITS = json.loads((Path(__file__).parent / 'axes.json').read_text())['thresholds']
# Each question: (text, {answer: next question or step})
TREE = {
    'applies': ('Does the item apply here?', {'no': 'SKIP', 'yes': 'known'}),
    'known': ('Is there an answer?', {'no': 'TEST', 'yes': 'whose'}),
    'whose': ('Is it a matter of opinion?', {'yes': 'decided', 'no': 'sure'}),
    'decided': ('Has Avi decided?', {'not finally': 'ASK_AVI', 'agrees': 'DONE', 'disagrees': 'strict'}),
    'sure': (f"Are we sure enough? Strict items need {LIMITS['sure_strict']}, others {LIMITS['sure']}", {'yes': 'good', 'no': 'missing'}),
    'missing': ('What is missing?', {'data': 'TEST', 'what the data means': 'ASK'}),
    'good': ('Is the answer good?', {'yes': 'DONE', 'no': 'strict', "can't say": 'ACCEPT'}),
    'strict': ('Is the item strict?', {'yes': 'FIX', 'no': 'WEIGH'})}
# Each step: (what to do, color on the sheet). The order is the order of importance.
STEPS = {
    'FIX': ('🔧 Fix it. The case fails until then', 'red'),
    'TEST': ('🔬 Get the data: run a test, or look it up', 'open'),
    'ASK': ('💬 Ask the person who knows what it means', 'open'),
    'ASK_AVI': ('🙋 Avi decides', 'open'),
    'ACCEPT': ('🙋 Avi decides whether this is acceptable', 'open'),
    'WEIGH': ('⚖️ Fix it, or accept it and write down why', 'red'),
    'DONE': ('✅ Nothing to do', 'green'),
    'SKIP': ('➖ Nothing to do, does not apply', 'skip')}

def walk(item):
    """`item` holds one answer for each question that comes up. Returns the step, and the path to it."""
    at, path = 'applies', []
    while at not in STEPS: path.append((at, item[at])); at = TREE[at][1][item[at]]
    return at, path

def mermaid():
    out = ['flowchart TD']
    for k, (q, answers) in TREE.items():
        out.append(f'  {k}(["{q}"])')
        out += [f'  {k} -->|"{a}"| {to}' for a, to in answers.items()]
    out += [f'  {k}["{t}"]' for k, (t, _) in STEPS.items()]
    for color, style in (('red', 'fill:#ffd7d5,stroke:#b42318'), ('open', 'fill:#fff1c2,stroke:#a15c00'), ('green', 'fill:#d3f5dc,stroke:#1b6e3c'), ('skip', 'fill:#eeeeee,stroke:#777777')):
        out += [f'  classDef {color} {style},color:#111111', f"  class {','.join(k for k, s in STEPS.items() if s[1] == color)} {color}"]
    return '\n'.join(out)
if __name__ == '__main__': print(mermaid())
