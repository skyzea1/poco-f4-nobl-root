"""Assemble the self-contained RootMyPoco HTML design review from modular sources."""
from pathlib import Path

HERE = Path(__file__).resolve().parent
SRC = HERE / "src"
OUT = HERE / "index.html"


def read(name: str) -> str:
    return (SRC / name).read_text(encoding="utf-8").strip()


html = read("template.html")
keys = ["a", "b", "c", "d", "e", "f", "g", "h", "i"]
for key, name in {
    "{{SHELL_CSS}}": "shell.css",
    "{{TUNE_CSS}}": "tune.css",
    "{{COMPARE_CSS}}": "compare.css",
    "{{MIX_CSS}}": "mix.css",
    "{{MIX_WIZARD_CSS}}": "mix-wizard.css",
    "{{BOTTOM_CSS}}": "bottom.css",
    "{{FINAL_CSS}}": "final.css",
    "{{THEME_TOOLBAR_CSS}}": "themes-toolbar.css",
    "{{THEME_D_DARK_CSS}}": "theme-d-dark.css",
    "{{THEME_E_LIGHT_CSS}}": "theme-e-light.css",
    "{{THEME_I_DARK_CSS}}": "theme-i-dark.css",
    "{{THEME_FINAL_E_CSS}}": "theme-final-e.css",
    "{{THEME_FINAL_D_CSS}}": "theme-final-d.css",
    "{{THEME_FINAL_I_CSS}}": "theme-final-i.css",
    **{f"{{{{{k.upper()}_CSS}}}}": f"{k}.css" for k in keys},
    **{f"{{{{{k.upper()}_HTML}}}}": f"{k}.html" for k in keys},
    "{{APP_JS}}": "app.js",
}.items():
    html = html.replace(key, read(name))
assert "{{" not in html, "unreplaced template token"
OUT.write_text(html, encoding="utf-8", newline="\n")
print(f"built {OUT.name}: {OUT.stat().st_size} bytes, {html.count(chr(10)) + 1} lines, {len(keys)} directions")
