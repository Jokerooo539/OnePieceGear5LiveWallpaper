#!/usr/bin/env python3
"""Apply conservative mobile optimizations without changing canvas compositing."""
from pathlib import Path

path = Path("app/src/main/assets/index.html")
html = path.read_text(encoding="utf-8")

replacements = [
    ("const DPR=Math.min(window.devicePixelRatio||1,2);",
     "const DPR=Math.min(window.devicePixelRatio||1,1);"),
    ("const TRAIL_LENGTH=60;", "const TRAIL_LENGTH=36;"),
    ("let HEAD_RADIUS=190;", "let HEAD_RADIUS=190;\n  let viewWidth=0,viewHeight=0;"),
    ("const w=hero.offsetWidth,h=hero.offsetHeight;\n    canvas.width=w*DPR;",
     "const w=hero.offsetWidth,h=hero.offsetHeight;\n    viewWidth=w; viewHeight=h;\n    canvas.width=w*DPR;"),
    ("const w=hero.offsetWidth,h=hero.offsetHeight;\n    smooth.x+=(mouse.x-smooth.x)*0.13;",
     "const w=viewWidth,h=viewHeight;\n    smooth.x+=(mouse.x-smooth.x)*0.20;"),
    ("smooth.y+=(mouse.y-smooth.y)*0.13;",
     "smooth.y+=(mouse.y-smooth.y)*0.20;"),
]
for old, new in replacements:
    count = html.count(old)
    if count != 1:
        raise SystemExit(f"Expected one occurrence of {old!r}, found {count}")
    html = html.replace(old, new, 1)

touch_move = """  hero.addEventListener('touchmove',function(e){
    const r=hero.getBoundingClientRect(); const t=e.touches[0];
    mouse.x=t.clientX-r.left; mouse.y=t.clientY-r.top;
    hint.style.opacity=0;
  },{passive:true});"""
touch_start = """  hero.addEventListener('touchstart',function(e){
    const r=hero.getBoundingClientRect(); const t=e.touches[0];
    mouse.x=t.clientX-r.left; mouse.y=t.clientY-r.top;
    hint.style.opacity=0;
  },{passive:true});
"""
if html.count(touch_move) != 1:
    raise SystemExit("Could not find expected touchmove handler")
html = html.replace(touch_move, touch_start + touch_move, 1)
path.write_text(html, encoding="utf-8")
print("Applied conservative mobile tuning; preserved transparent canvas compositing.")
