#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Merge library AAR manifests into the app manifest (permissions + app children)."""
import os, sys, xml.etree.ElementTree as ET

ANDROID = "http://schemas.android.com/apk/res/android"
TOOLS = "http://schemas.android.com/tools"
ET.register_namespace("android", ANDROID)
ET.register_namespace("tools", TOOLS)
PKG = "io.github.warage.autoscreentranslate"

def clean(el):
    for k in list(el.attrib):
        if k.startswith("{" + TOOLS + "}"):
            del el.attrib[k]
        elif isinstance(el.attrib[k], str):
            el.attrib[k] = el.attrib[k].replace("${applicationId}", PKG)
    for c in el:
        clean(c)

def main():
    app_manifest, out_path, lib_manifests = sys.argv[1], sys.argv[2], sys.argv[3:]
    tree = ET.parse(app_manifest); root = tree.getroot()
    app = root.find("application")
    have_perm = {e.get(f"{{{ANDROID}}}name") for e in root.findall("uses-permission")}
    have_child = {(e.tag, e.get(f"{{{ANDROID}}}name")): e for e in app}
    packages = []
    for path in lib_manifests:
        try:
            lib = ET.parse(path).getroot()
        except Exception:
            continue
        pkg = lib.get("package")
        if pkg and pkg != PKG:
            packages.append(pkg)
        for perm in lib.findall("uses-permission"):
            name = perm.get(f"{{{ANDROID}}}name")
            if name and name not in have_perm:
                have_perm.add(name); clean(perm); root.insert(0, perm)
        lib_app = lib.find("application")
        if lib_app is None:
            continue
        for child in list(lib_app):
            key = (child.tag, child.get(f"{{{ANDROID}}}name"))
            clean(child)
            if key[1] and key in have_child:
                # AndroidX Startup and ML Kit contribute multiple initializers
                # under the same provider or discovery service across AARs.
                target = have_child[key]
                seen = {m.get(f"{{{ANDROID}}}name") for m in target.findall("meta-data")}
                for meta in child.findall("meta-data"):
                    name = meta.get(f"{{{ANDROID}}}name")
                    if name and name not in seen:
                        target.append(meta)
                        seen.add(name)
                continue
            have_child[key] = child
            app.append(child)
    tree.write(out_path, encoding="utf-8", xml_declaration=True)
    print(":".join(sorted(set(packages))))

if __name__ == "__main__":
    main()
