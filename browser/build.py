"""Rebuilds HueKnew-browser.html from template.html and the app's current questions."""
import json, pathlib
here = pathlib.Path(__file__).resolve().parent; root = here.parent
read = lambda p: p.read_text(encoding="utf-8")
colors = ["blue", "yellow", "green", "pink", "purple", "orange"]
props = dict(l.split("=", 1) for l in read(root / "gradle.properties").splitlines() if "=" in l and not l.startswith("#"))
data = {
    "builtIn": "\n".join(read(root / f"app/src/main/assets/questions/{c}.txt") for c in colors),
    "updates": read(root / "question-updates/questions.txt"),
    "url": props["hueknew.questionsUrl"].strip(),
}
js = json.dumps(data, ensure_ascii=False).replace("</", "<\\/")
(root / "HueKnew-browser.html").write_text(read(here / "template.html").replace("/*DATA*/", js), encoding="utf-8")
