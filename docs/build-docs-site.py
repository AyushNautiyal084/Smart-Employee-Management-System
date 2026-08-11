#!/usr/bin/env python3
"""Build docs/documentation.html — the full SEMS enterprise docs site."""
import pathlib
import re

OUT_HTML = pathlib.Path("C:/Users/shaka/OneDrive/Desktop/smart-employee-management-system/docs/documentation.html")
FONTS_DIR = pathlib.Path("C:/Users/shaka/AppData/Local/Temp/sems-b64")
DOCS_DIR  = pathlib.Path("C:/Users/shaka/OneDrive/Desktop/smart-employee-management-system/docs")

def load_b64(name):
    return (FONTS_DIR / f"{name}.b64").read_text().strip()

FONT_CSS = f"""
@font-face{{font-family:'IBM Plex Sans';font-weight:400;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_SANS_400')}) format('woff2')}}
@font-face{{font-family:'IBM Plex Sans';font-weight:500;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_SANS_500')}) format('woff2')}}
@font-face{{font-family:'IBM Plex Sans';font-weight:600;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_SANS_600')}) format('woff2')}}
@font-face{{font-family:'IBM Plex Sans Condensed';font-weight:500;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_CON_500')}) format('woff2')}}
@font-face{{font-family:'IBM Plex Sans Condensed';font-weight:600;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_CON_600')}) format('woff2')}}
@font-face{{font-family:'IBM Plex Mono';font-weight:400;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_MONO_400')}) format('woff2')}}
@font-face{{font-family:'IBM Plex Mono';font-weight:600;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_MONO_600')}) format('woff2')}}
""".strip()

DOCS = [
    ("srs",           "SRS",              "Software Requirements Specification"),
    ("architecture",   "Architecture",     "System Design & Architecture"),
    ("api",           "API Reference",    "REST API Documentation"),
    ("database-design","Database Design",  "Schema, Tables & ERD"),
    ("deployment",    "Deployment",       "Docker & Production Deploy"),
    ("developer-guide","Developer Guide",  "Setup, Patterns & Workflow"),
    ("user-manual",   "User Manual",      "Employee & Manager Guide"),
    ("admin-manual",  "Admin Manual",     "HR & Admin Operations"),
    ("testing-guide", "Testing Guide",    "QA Strategy & Test Cases"),
]

def md_to_html(text):
    """Minimal markdown-to-HTML converter for the docs content."""
    # fenced code blocks
    text = re.sub(r'```(\w*)\n(.*?)```', lambda m: f'<pre><code class="lang-{m.group(1)}">{m.group(2).replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")}</code></pre>', text, flags=re.DOTALL)
    # inline code
    text = re.sub(r'`([^`]+)`', r'<code>\1</code>', text)
    # bold
    text = re.sub(r'\*\*([^*]+)\*\*', r'<strong>\1</strong>', text)
    # italic
    text = re.sub(r'\*([^*]+)\*', r'<em>\1</em>', text)
    # headers
    lines = text.split('\n')
    out = []
    for line in lines:
        m = re.match(r'^(#{1,6})\s+(.*)', line)
        if m:
            lvl = len(m.group(1))
            out.append(f'<h{lvl}>{m.group(2)}</h{lvl}>')
        elif line.strip():
            out.append(f'<p>{line}</p>')
        else:
            out.append('')
    text = '\n'.join(out)
    # tables
    text = _convert_tables(text)
    # unordered lists
    text = re.sub(r'(<p>[-*]\s+(.+?)</p>)', lambda m: f'<li>{m.group(2)}</li>', text)
    text = re.sub(r'(<li>.*?</li>\n?)+', lambda m: f'<ul>{"".join(m.group().splitlines())}</ul>', text, flags=re.DOTALL)
    return text

def _convert_tables(text):
    """Convert markdown tables to HTML."""
    lines = text.split('\n')
    result = []
    i = 0
    while i < len(lines):
        line = lines[i]
        if re.match(r'^\|.+\|$', line) and not re.match(r'^\|[-| :]+\|$', line):
            # header row
            headers = [c.strip() for c in line.split('|')[1:-1]]
            i += 1
            # separator
            if i < len(lines) and re.match(r'^\|[-| :]+\|$', lines[i]):
                i += 1
            # body rows
            rows = []
            while i < len(lines) and re.match(r'^\|.+\|$', lines[i]):
                if not re.match(r'^\|[-| :]+\|$', lines[i]):
                    cols = [c.strip() for c in lines[i].split('|')[1:-1]]
                    rows.append(cols)
                i += 1
            # build table
            th = ''.join(f'<th>{h}</th>' for h in headers)
            tb = ''.join('<tr>' + ''.join(f'<td>{c}</td>' for c in r) + '</tr>' for r in rows)
            result.append(f'<div class="table-wrap"><table><thead><tr>{th}</tr></thead><tbody>{tb}</tbody></table></div>')
        else:
            result.append(line)
            i += 1
    return '\n'.join(result)

def build_nav():
    items = []
    for slug, label, subtitle in DOCS:
        items.append(f'<a href="#{slug}" class="nav-item"><span class="nav-label">{label}</span><span class="nav-sub">{subtitle}</span></a>')
    return '\n'.join(items)

def build_sections():
    parts = []
    for slug, label, subtitle in DOCS:
        src = DOCS_DIR / f"{slug}.md"
        raw = src.read_text(encoding='utf-8')
        # strip title frontmatter
        raw = re.sub(r'^<title>.*?</title>', '', raw, flags=re.DOTALL)
        raw = re.sub(r'^> .*\n', '', raw, flags=re.MULTILINE)
        html_body = md_to_html(raw)
        parts.append(f'''
<section id="{slug}">
  <div class="section-header">
    <h2>{label}</h2>
    <p class="section-sub">{subtitle}</p>
  </div>
  <div class="doc-body">
    {html_body}
  </div>
</section>''')
    return '\n'.join(parts)

HTML = f'''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>SEMS — Enterprise Documentation</title>
<style>
{FONT_CSS}
:root{{
  --bg:#0B0D10;--surface:#13161B;--surface2:#1A1E24;--border:#22272E;
  --text:#E4E6EB;--text2:#8B9099;--text3:#5C6170;
  --amber:#F5A623;--amber-dim:#B8831A;--amber-light:#FDE68A;
  --emerald:#34D399;--rose:#F43F5E;--blue:#60A5FA;--violet:#A78BFA;
  --code-bg:#0E1014;--mono:'IBM Plex Mono',monospace;
  --condensed:'IBM Plex Sans Condensed',sans-serif;
  --sans:'IBM Plex Sans',sans-serif;
}}
@media(prefers-color-scheme:light){{:root:not([data-theme="dark"]){{
  --bg:#F7F8FA;--surface:#FFFFFF;--surface2:#F0F1F4;--border:#D1D5DB;
  --text:#111827;--text2:#4B5563;--text3:#9CA3AF;--code-bg:#F5F5F5;
}}}}
:root[data-theme="light"]{{
  --bg:#F7F8FA;--surface:#FFFFFF;--surface2:#F0F1F4;--border:#D1D5DB;
  --text:#111827;--text2:#4B5563;--text3:#9CA3AF;--code-bg:#F5F5F5;
}}
*,*::before,*::after{{box-sizing:border-box;margin:0;padding:0}}
html{{font-size:16px;scroll-behavior:smooth}}
body{{font-family:var(--sans);background:var(--bg);color:var(--text);line-height:1.7}}

/* ── Layout ── */
.layout{{display:flex;min-height:100vh}}
.sidebar{{width:260px;flex-shrink:0;background:var(--surface);border-right:1px solid var(--border);
  position:sticky;top:0;height:100vh;overflow-y:auto;padding:1.5rem 0}}
.main{{flex:1;min-width:0;max-width:860px;margin:0 auto;padding:2rem 2rem 4rem}}
@media(max-width:768px){{.sidebar{{display:none}}.main{{padding:1.5rem 1rem}}}}

/* ── Sidebar ── */
.sidebar-logo{{font-family:var(--condensed);font-weight:600;font-size:1.1rem;
  color:var(--amber);padding:0 1.25rem 1.25rem;border-bottom:1px solid var(--border);
  letter-spacing:-0.01em}}
.sidebar-logo span{{display:block;font-size:0.72rem;color:var(--text3);font-weight:400;
  font-family:var(--mono);letter-spacing:0;margin-top:0.2rem}}
.nav-item{{display:flex;flex-direction:column;padding:0.6rem 1.25rem;
  color:var(--text2);text-decoration:none;font-size:0.84rem;
  border-left:3px solid transparent;transition:all 0.15s}}
.nav-item:hover{{background:var(--surface2);color:var(--text);
  border-left-color:var(--amber);text-decoration:none}}
.nav-label{{font-weight:500}}
.nav-sub{{font-size:0.7rem;color:var(--text3);margin-top:0.05rem}}

/* ── Theme toggle ── */
.theme-toggle{{position:fixed;top:1rem;right:1.25rem;z-index:100;
  background:var(--surface);border:1px solid var(--border);border-radius:6px;
  padding:0.35rem 0.6rem;cursor:pointer;font-size:0.8rem;color:var(--text);
  font-family:var(--sans)}}

/* ── Sections ── */
section{{padding-top:2rem}}
.section-header{{margin-bottom:1.5rem;padding-bottom:1rem;
  border-bottom:2px solid var(--amber)}}
h2{{font-family:var(--condensed);font-size:1.6rem;font-weight:600;
  color:var(--amber);letter-spacing:-0.01em}}
.section-sub{{color:var(--text3);font-size:0.78rem;margin-top:0.25rem}}

/* ── Content ── */
.doc-body h2{{font-family:var(--condensed);font-size:1.3rem;font-weight:600;
  color:var(--amber);margin-top:2.5rem;margin-bottom:0.75rem;
  padding-bottom:0.4rem;border-bottom:1px solid var(--border)}}
.doc-body h3{{font-family:var(--condensed);font-size:1.05rem;font-weight:600;
  color:var(--text);margin-top:2rem;margin-bottom:0.5rem}}
.doc-body p{{color:var(--text2);font-size:0.88rem;margin-bottom:0.75rem;max-width:72ch}}
.doc-body ul,.doc-body ol{{color:var(--text2);font-size:0.88rem;
  padding-left:1.5rem;margin-bottom:1rem}}
.doc-body li{{margin-bottom:0.3rem}}
.doc-body strong{{color:var(--text);font-weight:500}}
.doc-body em{{font-style:italic}}

/* ── Code ── */
.doc-body code{{font-family:var(--mono);font-size:0.8em;background:var(--code-bg);
  padding:0.12em 0.35em;border-radius:3px;color:var(--amber-light)}}
.doc-body pre{{background:var(--code-bg);border:1px solid var(--border);border-radius:6px;
  padding:1rem;overflow-x:auto;font-size:0.78rem;line-height:1.55;
  font-family:var(--mono);color:var(--text);margin:1rem 0}}
.doc-body pre code{{background:transparent;padding:0;font-size:0.82em}}

/* ── Tables ── */
.table-wrap{{overflow-x:auto;margin:1rem 0;border-radius:6px;border:1px solid var(--border)}}
table{{width:100%;border-collapse:collapse;font-size:0.82rem}}
th{{font-family:var(--condensed);font-weight:500;color:var(--text2);
  text-transform:uppercase;letter-spacing:0.04em;background:var(--surface);
  padding:0.55rem 0.85rem;text-align:left;font-size:0.72rem}}
td{{color:var(--text2);padding:0.5rem 0.85rem;border-top:1px solid var(--border)}}
tr:hover td{{background:var(--surface2)}}

/* ── Cards ── */
.doc-body .card{{background:var(--surface);border:1px solid var(--border);
  border-radius:8px;padding:1rem 1.25rem;margin:1rem 0}}
.doc-body .card.info{{border-left:3px solid var(--blue)}}
.doc-body .card.ok{{border-left:3px solid var(--emerald)}}
.doc-body .card.hl{{border-left:3px solid var(--amber)}}

/* ── Badges ── */
.badge{{display:inline-block;font-family:var(--mono);font-size:0.68rem;
  padding:0.1em 0.45em;border-radius:3px;font-weight:500;margin-right:0.3rem}}
.badge.pk{{background:rgba(245,166,35,0.15);color:var(--amber)}}
.badge.fk{{background:rgba(96,165,250,0.15);color:var(--blue)}}

/* ── Mermaid ── */
.mermaid-wrap{{background:var(--surface);border:1px solid var(--border);
  border-radius:8px;padding:1.25rem;margin:1.25rem 0;overflow-x:auto}}
.mermaid-wrap p{{font-size:0.76rem;color:var(--text3);margin-top:0.75rem;font-style:italic}}
pre.mermaid{{font-size:0.7rem}}
</style>
</head>
<body>
<button class="theme-toggle" onclick="toggleTheme()">&#9684; Theme</button>
<div class="layout">
<aside class="sidebar">
<div class="sidebar-logo">SEMS Docs<span>Enterprise Documentation v1.0</span></div>
''' + build_nav() + f'''
</aside>
<main class="main">
''' + build_sections() + '''
</main>
</div>
<script>
function toggleTheme(){
  var r=document.documentElement,d=r.getAttribute('data-theme');
  if(d==='dark'){{r.removeAttribute('data-theme');localStorage.setItem('sems-theme','light');}}
  else if(d==='light'){{r.removeAttribute('data-theme');localStorage.setItem('sems-theme','system');}}
  else{{r.setAttribute('data-theme','dark');localStorage.setItem('sems-theme','dark');}}
}}
var t=localStorage.getItem('sems-theme');
if(t==='dark'||t==='light')r.setAttribute('data-theme',t);
</script>
</body>
</html>'''

OUT_HTML.write_text(HTML, encoding='utf-8')
print(f"Written: {OUT_HTML}")
print(f"Size: {OUT_HTML.stat().st_size:,} bytes")