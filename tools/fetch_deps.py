#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Resolve ML Kit AAR/JAR dependencies from Google Maven + Maven Central.

No Gradle: walks POMs transitively, keeps the highest version on conflict,
downloads artifacts into the cache dir given as argv[1].
"""
import json, os, re, sys, urllib.request, xml.etree.ElementTree as ET

REPOS = ["https://dl.google.com/dl/android/maven2/",
         "https://repo1.maven.org/maven2/"]
ROOTS = [("com.google.mlkit", "text-recognition-chinese", "16.0.1"),
         ("com.google.mlkit", "text-recognition-japanese", "16.0.1"),
         ("com.google.mlkit", "text-recognition-korean", "16.0.1"),
         ("com.google.mlkit", "text-recognition", "16.0.1"),
         ("com.google.mlkit", "translate", "17.0.3")]
NS = {"m": "http://maven.apache.org/POM/4.0.0"}

def fetch(url):
    req = urllib.request.Request(url, headers={"User-Agent": "AutoScreenTranslate-build"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read()

def path_of(g, a, v, ext):
    return f"{g.replace('.', '/')}/{a}/{v}/{a}-{v}.{ext}"

def get_pom(g, a, v):
    for repo in REPOS:
        try:
            return ET.fromstring(fetch(repo + path_of(g, a, v, "pom")))
        except Exception:
            continue
    raise SystemExit(f"POM not found: {g}:{a}:{v}")

def text(el, tag):
    c = el.find(f"m:{tag}", NS)
    return c.text.strip() if c is not None and c.text else None

def pom_info(g, a, v, depth=0):
    root = get_pom(g, a, v)
    props = {}
    pel = root.find("m:properties", NS)
    if pel is not None:
        for c in pel:
            props[c.tag.split('}')[-1]] = (c.text or "").strip()
    props.setdefault("project.version", v); props.setdefault("project.groupId", g)
    managed = {}
    parent = root.find("m:parent", NS)
    if parent is not None and depth < 6:
        pg, pa, pv = text(parent, "groupId"), text(parent, "artifactId"), text(parent, "version")
        pprops, pmanaged, _ = pom_info(pg, pa, pv, depth + 1)
        props = {**pprops, **props}; managed.update(pmanaged)
    dm = root.find("m:dependencyManagement/m:dependencies", NS)
    if dm is not None:
        for d in dm.findall("m:dependency", NS):
            managed[(text(d, "groupId"), text(d, "artifactId"))] = text(d, "version")
    def sub(s):
        if not s: return s
        return re.sub(r"\$\{([^}]+)\}", lambda m: props.get(m.group(1), m.group(0)), s)
    deps = []
    del_el = root.find("m:dependencies", NS)
    if del_el is not None:
        for d in del_el.findall("m:dependency", NS):
            scope = text(d, "scope") or "compile"
            if scope in ("test", "provided", "system"): continue
            if (text(d, "optional") or "false") == "true": continue
            dg, da = sub(text(d, "groupId")), sub(text(d, "artifactId"))
            dv = sub(text(d, "version")) or sub(managed.get((dg, da)))
            if dv: dv = dv.strip("[]()").split(",")[0]
            if not dv or "${" in dv: continue
            deps.append((dg, da, dv))
    packaging = text(root, "packaging") or "jar"
    return props, managed, (packaging, deps)

def vkey(v):
    parts = re.split(r"[.\-]", v)
    return tuple((0, int(p)) if p.isdigit() else (1, p) for p in parts)

def main():
    cache = sys.argv[1]
    os.makedirs(cache, exist_ok=True)
    index = os.path.join(cache, "deps.json")
    if os.path.exists(index):
        deps = json.load(open(index))
        if deps and all(os.path.exists(os.path.join(cache, d["file"])) for d in deps):
            print(f"{len(deps)} dependencies (cached)")
            return
    chosen = {}
    queue = list(ROOTS)
    seen = set()
    while queue:
        g, a, v = queue.pop(0)
        key = (g, a)
        if key in chosen and vkey(chosen[key]) >= vkey(v):
            continue
        chosen[key] = v
        if (g, a, v) in seen: continue
        seen.add((g, a, v))
        _, _, (_, deps) = pom_info(g, a, v)
        queue.extend(deps)
    # second pass: ensure chosen versions' deps are included
    changed = True
    while changed:
        changed = False
        for (g, a), v in list(chosen.items()):
            if (g, a, v) in seen: continue
            seen.add((g, a, v)); changed = True
            _, _, (_, deps) = pom_info(g, a, v)
            for dg, da, dv in deps:
                if (dg, da) not in chosen or vkey(dv) > vkey(chosen[(dg, da)]):
                    chosen[(dg, da)] = dv
    out = []
    for (g, a), v in sorted(chosen.items()):
        _, _, (packaging, _) = pom_info(g, a, v)
        exts = ["aar", "jar"] if packaging == "aar" else ["jar", "aar"]
        fname = None
        for ext in exts:
            fname = f"{a}-{v}.{ext}"
            dest = os.path.join(cache, fname)
            if os.path.exists(dest) and os.path.getsize(dest) > 0:
                break
            ok = False
            for repo in REPOS:
                try:
                    data = fetch(repo + path_of(g, a, v, ext))
                    open(dest, "wb").write(data); ok = True; break
                except Exception:
                    continue
            if ok: break
            fname = None
        if not fname:
            raise SystemExit(f"artifact not found: {g}:{a}:{v}")
        out.append({"group": g, "artifact": a, "version": v, "file": fname})
        print(f"dep {g}:{a}:{v} -> {fname}")
    json.dump(out, open(os.path.join(cache, "deps.json"), "w"), indent=1)
    print(f"{len(out)} dependencies")

if __name__ == "__main__":
    main()
