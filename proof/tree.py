"""The decision tree: from one answer to the next step. `python3 proof/tree.py` prints it as a Mermaid drawing.

The drawing and the scripts use the same TREE, so they can't differ."""
import json
from pathlib import Path
LIMITS = json.loads((Path(__file__).parent / 'axes.json').read_text())['thresholds']
# Each question: (text, {answer: next question or step})
START = "We check one version of the code with one question at a time. Example: Does PR 37 follow Tony's spec?"
TREE = {
    'asked': ('Is it clear what is being asked: the steps, what happens now, and what was expected?', {'no': 'STOP', 'yes': 'applies'}),
    'applies': ('Does this question make sense for this bug or feature?', {'no': 'SKIP', 'yes': 'code'}),
    'code': ('Do we need to know what the code does to answer it?', {'yes': 'today', 'no': 'defined'}),
    'today': (f"Do we know what the code does today? At least {LIMITS['sure_strict']} of 5 sure if it is a strict requirement, {LIMITS['sure']} of 5 if not", {'no': 'TEST', 'yes': 'defined'}),
    'defined': ('Is it written down or decided what the code should do?', {'no': 'ASK', 'yes': 'good'}),
    'good': ('Does the code do that?', {'yes': 'DONE', 'no': 'strict'}),
    'strict': ('Is it a strict requirement?', {'yes': 'FIX', 'no': 'WEIGH'})}
# Each step: (what to do, color on the sheet). The order is the order of importance.
STEPS = {
    'STOP': ('🛑 Stop. Ask first. Build and test nothing yet', 'open'),
    'FIX': ('🔧 Fix the code. This version fails until then', 'red'),
    'TEST': ('🔬 Write a draft claim, and prove it with a red-green, non-vacuous test', 'open'),
    'ASK': ('💬 Ask a person what the code should do. Build nothing yet', 'open'),
    'WEIGH': ('⚖️ Fix it, or accept it and write down why', 'red'),
    'DONE': ('✅ Nothing to do', 'green'),
    'SKIP': ('➖ Skip the question', 'skip')}

def walk(item):
    """`item` holds one answer for each question that comes up. Returns the step, and the path to it."""
    at, path = 'asked', []
    while at not in STEPS: path.append((at, item[at])); at = TREE[at][1][item[at]]
    return at, path

def mermaid():
    out = ['flowchart TD', f'  start["{START}"]', '  start --> asked']
    for k, (q, answers) in TREE.items():
        out.append(f'  {k}(["{q}"])')
        out += [f'  {k} -->|"{a}"| {to}' for a, to in answers.items()]
    out += [f'  {k}["{t}"]' for k, (t, _) in STEPS.items()]
    for color, style in (('red', 'fill:#ffd7d5,stroke:#b42318'), ('open', 'fill:#fff1c2,stroke:#a15c00'), ('green', 'fill:#d3f5dc,stroke:#1b6e3c'), ('skip', 'fill:#eeeeee,stroke:#777777')):
        out += [f'  classDef {color} {style},color:#111111', f"  class {','.join(k for k, s in STEPS.items() if s[1] == color)} {color}"]
    out += ['  classDef start fill:#e3efff,stroke:#1f4e8c,color:#111111', '  class start start']
    return '\n'.join(out)
if __name__ == '__main__': print(mermaid())
