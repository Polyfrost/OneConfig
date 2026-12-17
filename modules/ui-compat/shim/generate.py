import argparse
import glob
import os
import re
import shutil
import subprocess
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from kotlin import angle_match, class_members, find_top, match, parse_file, read_annotation, split_top

OLD = "org.polyfrost.oneconfig.api.ui.v1"
NEW = "org.polyfrost.design.ui"
COMPAT = OLD + ".internal.compat"
V1_ROOT = "modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1"
RENAMES = {
    "OneConfigTheme": "PolyTheme",
    "OneConfigUITheme": "PolyThemeData",
    "OneConfigTypography": "PolyTypography",
    "OneConfigShapes": "PolyShapes",
    "OneConfigSpacing": "PolySpacing",
    "ProvideOneConfigTheme": "ProvidePolyTheme",
    "ProvideOneConfigTextContextMenu": "ProvideTextContextMenu",
    "oneConfigClickable": "control",
    "liquidGlass": "polyGlassSurface",
}
FILE_RENAMES = {"theme/OneConfigTheme.kt": "theme/PolyTheme.kt", "theme/OneConfigUITheme.kt": "theme/PolyThemeData.kt"}
EXTRA_FILES = {"components/Button.kt"}
WRAP = {
    "ConfirmRequest", "ContextMenuState", "GridReorderState", "NavItemState", "ReorderState", "StatusMessage",
    "ToastHandle", "RadialMenuState", "ThemeBuilder",
}
HAND_TYPES = {"OneConfigUITheme", "InteractionStateSource", "ColorPickerModel", "MenuAction", "TabItem", "ButtonStyle"}
EXTRA_TYPES = {"NotificationType": "notifications.v1", "PageText": "page"}
LISTS = {"List", "Collection", "Iterable"}
REMOVAL = "This will be removed in a later release."
LEGACY = "Part of the old OneConfig UI kit. " + REMOVAL
SUPPRESS_DEPRECATION = '// keeps the deprecated UI kit working on top of design-ui\n@file:Suppress("DEPRECATION")'


def rename(s):
    return re.sub(r"\b(" + "|".join(RENAMES) + r")\b", lambda m: RENAMES[m.group(1)], s)


def norm(s):
    return re.sub(r"\s+", "", rename(s or ""))


def key(d):
    return (norm(d.receiver), rename(d.name or ""), tuple(norm(p.type) for p in d.params))


def alias_for(name):
    if name.startswith("Kit") or name.startswith("kit"):
        return name
    return ("Kit" if name[:1].isupper() else "kit") + name[:1].upper() + name[1:]


class Type:
    def __init__(self, text):
        self.text = text.strip()
        self.nullable = False
        self.anns = []
        self.kind = "name"
        self.name = None
        self.args = []
        self.recv = None
        self.params = []
        self.ret = None
        s = self.text
        while s.startswith("@"):
            a, j = read_annotation(s, 0)
            self.anns.append(a)
            s = s[j:].strip()
        if s.startswith("(") and match(s, 0) >= len(s.rstrip("?")) - 1:
            end = match(s, 0)
            inner = Type(s[1:end])
            self.__dict__.update(inner.__dict__)
            self.anns = self.anns + inner.anns
            self.nullable = s[end + 1:].strip() == "?"
            self.text = text.strip()
            return
        arrow = find_top(s, lambda t, q: t.startswith("->", q))
        if arrow >= 0:
            self.kind = "fun"
            left = s[:arrow].strip()
            self.ret = Type(s[arrow + 2:])
            if left.startswith("suspend "):
                left = left[8:].strip()
            open_at = None
            j = 0
            while j < len(left):
                if left[j] == "(":
                    end = match(left, j)
                    if end == len(left) - 1:
                        open_at = j
                        break
                    j = end + 1
                    continue
                if left[j] == "<":
                    j = angle_match(left, j) + 1
                    continue
                j += 1
            self.recv = left[:open_at].rstrip(".").strip() or None
            self.params = []
            for p in split_top(left[open_at + 1:-1]):
                c = find_top(p, lambda t, q: t[q] == ":" and not t.startswith("::", q))
                self.params.append(Type(p[c + 1:] if c >= 0 and re.match(r"\s*\w+\s*:", p) else p))
            return
        if s.endswith("?"):
            self.nullable = True
            s = s[:-1].strip()
        m = re.match(r"[\w.]+", s)
        self.name = m.group(0)
        rest = s[m.end():].strip()
        if rest.startswith("<"):
            end = angle_match(rest, 0)
            self.args = [Type(a) for a in split_top(rest[1:end]) if a.strip() != "*"]


class Gen:
    def __init__(self, old_files, new_files):
        self.old_files = old_files
        self.types = {}
        self.new_index = {}
        self.new_members = {}
        self.new_classes = {}
        self.report = {"forwarded": 0, "kept": [], "hand": [], "deprecated": 0}
        for rel, (pkg, imports, fann, decls) in new_files.items():
            for d in decls:
                self.index_new(pkg, d)
        for rel, (pkg, imports, fann, decls) in old_files.items():
            for d in decls:
                self.register(pkg, d, None)
        for name, sub in EXTRA_TYPES.items():
            self.types[name] = {"kind": "hand", "pkg": "org.polyfrost.oneconfig.api." + sub, "decl": None}

    def index_new(self, pkg, d, owner=None):
        if d.visibility != "public":
            return
        if d.kind in ("fun", "val", "var"):
            self.new_index.setdefault((pkg, owner, key(d)), d)
            self.new_index.setdefault((pkg, owner, ("prop", d.name)) if d.kind != "fun" else (pkg, owner, key(d)), d)
        if d.kind in ("class", "interface", "object"):
            full = (owner + "." if owner else "") + d.name
            self.new_classes[(pkg, full)] = d
            for m in class_members(d)[1]:
                self.index_new(pkg, m, full)

    def register(self, pkg, d, outer):
        if d.visibility != "public" or d.kind not in ("class", "interface", "object"):
            return
        full = (outer + "." if outer else "") + d.name
        if d.kind == "object":
            kind = "object"
        elif "enum" in d.mods:
            kind = "enum"
        elif d.kind == "interface":
            kind = "sealed" if "sealed" in d.mods else "interface"
        elif "sealed" in d.mods:
            kind = "sealed"
        elif d.name in WRAP:
            kind = "wrap"
        elif d.name in HAND_TYPES:
            kind = "hand"
        else:
            kind = "copy"
        if d.name in HAND_TYPES:
            kind = "hand"
        newpkg = NEW + pkg[len(OLD):] if pkg.startswith(OLD) else None
        self.types[full] = {"kind": kind, "pkg": pkg, "decl": d, "newpkg": newpkg, "new": rename(full), "outer": outer}
        for m in class_members(d)[1]:
            self.register(pkg, m, full)

    def convertible(self, name):
        t = self.types.get(name)
        return t is not None and t["kind"] not in ("object", "interface")

    def needs(self, t):
        if t.kind == "fun":
            return any(self.needs(p) for p in t.params) or self.needs(t.ret) or (t.recv and self.convertible(t.recv.rstrip("?")))
        return self.convertible(t.name) or any(self.needs(a) for a in t.args)

    def conv(self, expr, t, to, live=False):
        if not self.needs(t):
            return expr
        fn = "toKit" if to == "k" else "toOld"
        back = "o" if to == "k" else "k"
        q = "?." if t.nullable else "."
        if t.kind == "name":
            if self.convertible(t.name):
                return expr + q + fn + "()"
            if t.name in LISTS and len(t.args) == 1:
                if live and t.name == "List":
                    mapped = "MappedList(%s) { %s }" % (expr, self.conv("it", t.args[0], to))
                    return "if (%s == null) null else %s" % (expr, mapped) if t.nullable else mapped
                return expr + q + "map { " + self.conv("it", t.args[0], to) + " }"
            raise NotImplementedError(t.text)
        names = ["a%d" % i for i in range(len(t.params))]
        args = [self.conv(n, p, back) for n, p in zip(names, t.params)]
        if t.recv:
            args.insert(0, self.conv("this", Type(t.recv), back))
        call = self.conv("%s(%s)" % ("f" if t.nullable else expr, ", ".join(args)), t.ret, to, True)
        lam = "{ " + (", ".join(names) + " -> " if names else "") + call + " }"
        if t.nullable:
            return "if (%s == null) null else %s.let { f -> %s }" % (expr, expr, lam)
        return lam


def resolve_base(repo, base):
    for ref in [base] if base else ["origin/v1", "v1"]:
        if subprocess.run(["git", "-C", repo, "rev-parse", "--verify", "--quiet", ref + "^{commit}"], capture_output=True).returncode == 0:
            return ref
    raise SystemExit("No v1 baseline found; pass --base")


def git_show(repo, base, path):
    return subprocess.run(["git", "-C", repo, "show", base + ":" + path], capture_output=True, check=True).stdout.decode("utf-8")


def load_old(repo, base, new_rel):
    out = {}
    listing = subprocess.run(["git", "-C", repo, "ls-tree", "-r", "--name-only", base, V1_ROOT + "/"], capture_output=True, check=True)
    for path in listing.stdout.decode().split():
        rel = path[len(V1_ROOT) + 1:]
        if not re.match(r"(a11y|components|theme)/[^/]+\.kt$", rel):
            continue
        if FILE_RENAMES.get(rel, rel) in new_rel or rel in EXTRA_FILES:
            out[rel] = parse_file(git_show(repo, base, path))
    return out


def load_new(path):
    out = {}
    if path.endswith(".jar"):
        with zipfile.ZipFile(path) as z:
            for n in z.namelist():
                if n.startswith("org/polyfrost/design/ui/") and n.endswith(".kt") and "/internal/" not in n:
                    out[n[len("org/polyfrost/design/ui/"):]] = parse_file(z.read(n).decode("utf-8"))
    else:
        base = os.path.join(path, "org", "polyfrost", "design", "ui")
        for f in glob.glob(os.path.join(base, "**", "*.kt"), recursive=True):
            rel = os.path.relpath(f, base).replace(os.sep, "/")
            if "/internal/" not in "/" + rel:
                out[rel] = parse_file(open(f, encoding="utf-8").read())
    return out


class FileGen:
    def __init__(self, gen, rel, pkg, imports, file_ann):
        self.g = gen
        self.rel = rel
        self.pkg = pkg
        self.newpkg = NEW + pkg[len(OLD):]
        self.imports = set(i for i in imports if ".internal." not in i or i.startswith(COMPAT))
        self.file_ann = [a for a in file_ann if not a.startswith("@file:Suppress")]
        self.out = []

    def imp_new(self, name, pkg=None):
        pkg = pkg or self.newpkg
        alias = alias_for(name)
        self.imports.add("%s.%s%s" % (pkg, name, "" if alias == name else " as " + alias))
        return alias

    def imp_compat(self, t):
        if t.kind == "fun" or t.args or True:
            self.imports.add(COMPAT + ".toKit")
            self.imports.add(COMPAT + ".toOld")

    def conv(self, expr, type_text, to, live=False):
        t = Type(type_text)
        r = self.g.conv(expr, t, to, live)
        if r != expr:
            self.imp_compat(t)
        if "MappedList(" in r:
            self.imports.add(COMPAT + ".MappedList")
        return r

    def head(self, d, extra_mods=()):
        anns = [retarget(a, self.newpkg) for a in d.annotations]
        mods = [m for m in d.mods if m not in ("override",)] + list(extra_mods)
        if "public" not in mods and d.visibility == "public":
            mods.insert(0, "public")
        return "\n".join(anns + [" ".join(mods)]) if anns else " ".join(mods)

    def params_text(self, d):
        return ",\n    ".join(p.text.strip() for p in d.params)

    def call_args(self, old, new, live=False):
        args = []
        for po, pn in zip(old.params, new.params):
            v = self.conv(po.name, po.type, "k", live)
            if po.vararg:
                v = "*" + (v if v == po.name else "(%s).toTypedArray()" % v)
            args.append("%s = %s" % (pn.name, v))
        return ", ".join(args)

    def fun(self, d, new, target, owner_kind=None, live=False):
        sig = "%s fun %s%s%s(%s)" % (
            self.head(d), d.type_params + " " if d.type_params else "", d.receiver + "." if d.receiver else "", d.name,
            "\n    " + self.params_text(d) + ",\n" if d.params else "",
        )
        if d.ret and d.ret != "Unit":
            sig += ": " + d.ret
        if d.where:
            sig += " " + d.where
        callee = target
        if d.receiver:
            recv = self.conv("this", d.receiver, "k")
            callee = recv + "." + target
        call = "%s(%s)" % (callee, self.call_args(d, new, live))
        if not d.ret or d.ret == "Unit":
            return sig + " {\n    " + call + "\n}"
        return sig + " = " + self.conv(call, d.ret, "o")

    def prop(self, d, new_expr, setter=True):
        getter_anns = re.match(r"\s*((?:@[\w.]+\s*)*)get\(", d.body or "")
        anns = getter_anns.group(1).strip() + " " if getter_anns else ""
        if not getter_anns:
            m = re.search(r"\n\s*((?:@[\w.]+\s*)*)get\(", d.body or "")
            anns = m.group(1).strip() + " " if m and m.group(1).strip() else ""
        typ = d.ret
        if not typ:
            raise NotImplementedError("untyped property " + d.name)
        if "const" in d.mods and (d.body or "").startswith("="):
            return "%s val %s: %s = %s" % (self.head(d), d.name, typ, d.body[1:].strip())
        if "@JvmField" in " ".join(d.annotations) or "const" in d.mods:
            mods = [m for m in d.mods if m != "const"]
            h = "\n".join([a for a in d.annotations if a != "@JvmField"] + ["@JvmField"] + [" ".join(mods or ["public"]) + " val"])
            return "%s %s: %s = %s" % (h, d.name, typ, self.conv(new_expr, typ, "o"))
        recv = d.receiver + "." if d.receiver else ""
        mutable = d.kind == "var" and setter and not re.search(r"(private|internal|protected) set", d.body or "")
        h = self.head(d) + (" var" if mutable else " val")
        text = "%s %s%s%s: %s\n    %sget() = %s" % (h, d.type_params + " " if d.type_params else "", recv, d.name, typ, anns, self.conv(new_expr, typ, "o"))
        if mutable:
            text += "\n    set(value) {\n        %s = %s\n    }" % (new_expr, self.conv("value", typ, "k"))
        return text

    def lookup(self, d, owner_new=None):
        return self.g.new_index.get((self.newpkg, owner_new, key(d))) or (
            self.g.new_index.get((self.newpkg, owner_new, ("prop", rename(d.name)))) if d.kind != "fun" else None)

    def closest(self, d):
        name = rename(d.name)
        best, score = None, -1
        for (pkg, owner, _), n in self.g.new_index.items():
            if pkg != self.newpkg or owner is not None or n.kind != "fun" or n.name != name:
                continue
            if bool(n.receiver) != bool(d.receiver):
                continue
            s = len({p.name for p in n.params} & {p.name for p in d.params})
            if s > score:
                best, score = n, s
        return best

    def deprecated(self, d, text, new=None):
        if d.visibility != "public":
            return text
        existing = [a for a in d.annotations if a.startswith("@Deprecated")]
        if existing:
            for a in existing:
                for cand in (a, retarget(a, self.newpkg)):
                    if cand in text:
                        text = text.replace(cand, removal_note(cand), 1)
                        break
            return text
        plain = '@Deprecated("%s")\n%s' % (LEGACY, text)
        if d.kind in ("class", "interface", "object"):
            name = rename(d.name)
            if (self.newpkg, name) not in self.g.new_classes:
                return plain
            expr = name
        elif d.kind == "fun":
            exact = new or self.lookup(d)
            new = exact or self.closest(d)
            if new is None:
                return plain
            names = {p.name for p in new.params}
            if exact:
                args = ["%s = %s%s" % (pn.name, "*" if po.vararg else "", po.name) for po, pn in zip(d.params, new.params)]
            else:
                args = ["%s = %s%s" % (po.name, "*" if po.vararg else "", po.name) for po in d.params if po.name in names]
            expr = "%s%s(%s)" % ("this." if d.receiver else "", new.name, ", ".join(args))
            name = new.name
        elif d.kind in ("val", "var"):
            new = new or self.lookup(d)
            if new is None:
                return plain
            expr = ("this." if d.receiver else "") + new.name
            name = new.name
        else:
            return plain
        target = "%s.%s" % (self.newpkg, name)
        self.g.report["deprecated"] += 1
        return '@Deprecated("Moved to design-ui as %s. %s", ReplaceWith("%s", "%s"))\n%s' % (target, REMOVAL, expr, target, text)

    def keep(self, d, why):
        self.g.report["kept"].append("%s:%s %s" % (self.rel, d.name, why))
        text = d.text
        for a in d.annotations:
            text = text.replace(a, retarget(a, self.newpkg), 1)
        return text

    def top(self, d):
        if d.visibility != "public":
            return None
        if d.kind == "fun":
            new = self.lookup(d)
            if not new:
                return self.deprecated(d, self.keep(d, "no match"))
            self.g.report["forwarded"] += 1
            return self.deprecated(d, self.fun(d, new, self.imp_new(new.name)), new)
        if d.kind in ("val", "var"):
            new = self.lookup(d)
            if not new:
                return self.deprecated(d, self.keep(d, "no match"))
            self.g.report["forwarded"] += 1
            target = self.imp_new(new.name)
            return self.deprecated(d, self.prop(d, ("this." if d.receiver else "") + target), new)
        if d.kind in ("class", "interface", "object"):
            return self.deprecated(d, self.type_decl(d, None))
        return self.deprecated(d, self.keep(d, "kind " + d.kind))

    def type_decl(self, d, outer):
        full = (outer + "." if outer else "") + d.name
        info = self.g.types.get(full)
        if info is None or info["kind"] == "hand":
            return self.keep(d, "hand type")
        newfull = rename(full)
        root = newfull.split(".")[0]
        alias = self.imp_new(root) if root != newfull.split(".")[0] or True else root
        ref = alias + newfull[len(root):]
        kind = info["kind"]
        if kind == "object":
            return self.object_decl(d, ref, newfull)
        if kind == "enum":
            return self.enum_decl(d, ref, newfull)
        if kind == "wrap":
            return self.wrap_decl(d, ref, newfull)
        if kind == "sealed" or kind == "copy" or kind == "interface":
            return self.copy_decl(d, ref, newfull)
        raise NotImplementedError(kind)

    def members(self, d, owner_new, target, via_instance, live=False):
        out = []
        entries, mems = class_members(d)
        for m in mems:
            if m.visibility != "public" or m.kind in ("constructor", "init"):
                continue
            if m.kind in ("class", "interface", "object"):
                r = self.type_decl(m, d.name if not getattr(d, "_outer", None) else d._outer + "." + d.name)
                if r:
                    out.append(r)
                continue
            if m.name in ("equals", "hashCode", "toString") and "override" in m.mods:
                out.append(m.text)
                continue
            new = self.lookup(m, owner_new)
            if not new:
                out.append(self.keep(m, "member no match in " + owner_new))
                continue
            self.g.report["forwarded"] += 1
            if m.kind == "fun":
                out.append(self.fun(m, new, target + "." + new.name, live=live))
            else:
                out.append(self.prop(m, target + "." + new.name))
        return out

    def body(self, parts):
        return "{\n" + indent("\n\n".join(parts)) + "\n}" if parts else ""

    def object_decl(self, d, ref, newfull):
        mems = self.members(d, newfull, ref, False)
        sup = " : " + d.supers.strip() if d.supers.strip() else ""
        return ("%s object %s%s %s" % (self.head(d), d.name if d.name != "Companion" else "", sup, self.body(mems))).replace("object  ", "object ").rstrip()

    def enum_decl(self, d, ref, newfull):
        entries, mems = class_members(d)
        names = []
        for e in entries:
            e = re.sub(r"\(.*\)\s*$", "", e.strip(), flags=re.S)
            e = re.sub(r"\{.*\}\s*$", "", e, flags=re.S).strip()
            names.append(e)
        parts = []
        for p in d.params:
            if "val" in p.mods and "private" not in p.mods and "internal" not in p.mods:
                parts.append("public val %s: %s\n    get() = %s" % (p.name, p.type, self.conv("toKit()." + p.name, p.type, "o")))
                self.imports.add(COMPAT + ".toKit")
        self.imports.add(COMPAT + ".toKit")
        parts += self.members(d, newfull, "toKit()", True)
        for i, part in enumerate(parts):
            if part.startswith("public object Companion") or part.startswith("@ExperimentalOneConfigUiApi\npublic companion"):
                pass
        text = "%s class %s {\n%s" % (self.head(d), d.name, indent(",\n".join(names)) + ";")
        if parts:
            text += "\n\n" + indent("\n\n".join(parts))
        return text + "\n}"

    def copy_decl(self, d, ref, newfull):
        kw = "interface" if d.kind == "interface" else "class"
        ctor = ""
        if d.params_text is not None:
            ctor = (" " + d.ctor_mods if d.ctor_mods else "") + "(\n" + indent(",\n".join(p.text.strip() for p in d.params)) + ",\n)"
        sup = " : " + d.supers.strip() if d.supers.strip() else ""
        entries, mems = class_members(d)
        parts = [m.text for m in mems if m.kind == "constructor" and m.visibility == "public"]
        if d.kind == "interface" or "sealed" in d.mods:
            for m in mems:
                if m.visibility == "public" and m.kind in ("class", "interface", "object"):
                    r = self.type_decl(m, newfull.split(".")[0] if False else d.name)
                    if r:
                        parts.append(r)
        else:
            self.imports.add(COMPAT + ".toKit")
            parts += self.members(d, newfull, "toKit()", True)
        return "%s %s %s%s%s%s %s" % (self.head(d), kw, d.name, d.type_params, ctor, sup, self.body(parts))

    def wrap_decl(self, d, ref, newfull):
        parts = []
        if not re.search(r"\b(internal|private)\b", d.ctor_mods):
            args = ", ".join("%s = %s" % (p.name, self.conv(p.name, p.type, "k")) for p in d.params)
            parts.append("public constructor(%s) : this(%s(%s), Unit)" % (", ".join(p.text.strip() for p in d.params), ref, args))
        for p in d.params:
            if "val" in p.mods and not set(p.mods) & {"private", "internal", "protected"}:
                parts.append("public val %s: %s\n    get() = %s" % (p.name, p.type, self.conv("kit." + p.name, p.type, "o")))
        parts += self.members(d, newfull, "kit", True, live=True)
        sup = " : " + d.supers.strip() if d.supers.strip() else ""
        parts.insert(0, "internal constructor(kit: %s%s) : this(kit, Unit)" % (ref, d.type_params))
        return "%s class %s%s private constructor(\n    internal val kit: %s%s,\n    // the marker only tells this constructor apart from the public one\n    @Suppress(\"UNUSED_PARAMETER\") marker: Unit,\n)%s %s" % (
            self.head(d), d.name, d.type_params, ref, d.type_params, sup, self.body(parts))

    def render(self, decls, hand=()):
        by_key = {k: text for k, _, text in hand}
        names = {name for _, name, _ in hand}
        placed = set()
        out = []
        kept = []
        for d in decls:
            k = hand_key(d)
            if k in by_key:
                # a hand-written public declaration takes the place of the generated one
                if d.visibility == "public":
                    out.append(by_key[k])
                    placed.add(k)
                continue
            before = len(self.g.report["kept"])
            r = self.top(d)
            if r:
                out.append(r)
                if len(self.g.report["kept"]) > before:
                    kept.append(r)
        private = [d for d in decls if d.visibility != "public" and d.kind in ("fun", "val", "var", "class", "object")
                   and hand_key(d) not in by_key and d.name not in names]
        used = set()
        kept = out + [text for _, _, text in hand]
        changed = True
        while changed:
            changed = False
            words = set(re.findall(r"\w+", chr(10).join(kept)))
            for d in private:
                if id(d) not in used and d.name in words:
                    used.add(id(d))
                    kept.append(d.text)
                    changed = True
        out += [d.text for d in private if id(d) in used]
        out += [text for k, _, text in hand if k not in placed]
        return out


def retarget(a, newpkg):
    if not a.startswith("@Deprecated") or "ReplaceWith" not in a:
        return a
    a = rename(a).replace(OLD + ".", NEW + ".")
    m = re.search(r'ReplaceWith\("([A-Za-z]\w*)[(.]', a)
    if m and '", "' not in a[m.start():]:
        a = a[:a.rindex(")", 0, a.rindex(")"))] + ', "%s.%s")' % (newpkg, m.group(1)) + a[a.rindex(")", 0, a.rindex(")")) + 1:]
    return a


def removal_note(a):
    if "HIDDEN" in a or "later release" in a:
        return a

    def note(m):
        msg = m.group(2).rstrip()
        if msg and not msg.endswith((".", "!", "?")):
            msg += "."
        return m.group(1) + (msg + " " if msg else "") + REMOVAL + '"'

    return re.sub(r'(@Deprecated\(\s*(?:message\s*=\s*)?")((?:[^"\\]|\\.)*)"', note, a, count=1)


def deprecate_plain(d):
    if d.visibility != "public":
        return d.text
    existing = [a for a in d.annotations if a.startswith("@Deprecated")]
    if not existing:
        return '@Deprecated("%s")\n%s' % (LEGACY, d.text)
    text = d.text
    for a in existing:
        text = text.replace(a, removal_note(a), 1)
    return text


def hand_key(d):
    if d.kind in ("class", "interface", "object"):
        return ("type", d.name)
    return (d.kind, key(d))


def indent(s):
    return "\n".join(("    " + l) if l.strip() else "" for l in s.split("\n"))


def conversions(g):
    lines = []
    imports = set()
    for full, t in sorted(g.types.items()):
        k = t["kind"]
        if k in ("object", "interface", "hand"):
            continue
        d = t["decl"]
        old_root = full.split(".")[0]
        new_full = rename(full)
        new_root = new_full.split(".")[0]
        imports.add("%s.%s" % (t["pkg"], old_root))
        alias = alias_for(new_root)
        imports.add("%s.%s%s" % (t["newpkg"], new_root, "" if alias == new_root else " as " + alias))
        o, n = full, alias + new_full[len(new_root):]
        tp = d.type_params
        gen = (tp + " ") if tp else ""
        var = re.sub(r"\b(\w+)\b", lambda m: m.group(1), tp)
        if k == "enum":
            low = (o[0].lower() + o[1:]).replace(".", "")
            lines.append("private val %sToKit by lazy { %s.entries.map { %s.valueOf(it.name) } }" % (low, o, n))
            lines.append("private val %sToOld by lazy { %s.entries.map { %s.valueOf(it.name) } }" % (low, n, o))
            lines.append("public fun %s.toKit(): %s = %sToKit[ordinal]" % (o, n, low))
            lines.append("public fun %s.toOld(): %s = %sToOld[ordinal]" % (n, o, low))
        elif k == "wrap":
            lines.append("public fun %s%s%s.toKit(): %s%s = kit" % (gen, o, var, n, var))
            lines.append("public fun %s%s%s.toOld(): %s%s = KitCompat.old(this) { %s(this) }" % (gen, n, var, o, var, o))
        elif k == "sealed":
            subs = [(f, s) for f, s in g.types.items() if s["decl"] is not None and (
                re.search(r"\b%s\b" % re.escape(d.name), s["decl"].supers or "") and s["pkg"] == t["pkg"])]
            ko = ["        is %s -> %s" % (star(f, s), "toKit()" if s["kind"] != "object" else alias_for(rename(f).split(".")[0]) + rename(f)[len(rename(f).split(".")[0]):]) for f, s in subs]
            kn = ["        is %s -> %s" % (star(alias_for(rename(f).split(".")[0]) + rename(f)[len(rename(f).split(".")[0]):], s), "toOld()" if s["kind"] != "object" else f) for f, s in subs]
            for f, s in subs:
                imports.add("%s.%s" % (s["pkg"], f.split(".")[0]))
                imports.add("%s.%s%s" % (s["newpkg"], rename(f).split(".")[0], "" if alias_for(rename(f).split(".")[0]) == rename(f).split(".")[0] else " as " + alias_for(rename(f).split(".")[0])))
            lines.append("public fun %s.toKit(): %s = when (this) {\n%s\n}" % (o, n, "\n".join(ko)))
            lines.append("public fun %s.toOld(): %s = when (this) {\n%s\n}" % (n, o, "\n".join(kn)))
        elif k == "copy":
            newd = g.new_classes.get((t["newpkg"], new_full))
            if newd is None:
                g.report["hand"].append(full + " (no new class)")
                continue
            fg = FileGen(g, "Conversions.kt", COMPAT, [], [])
            fg.newpkg = t["newpkg"]
            old_props = prop_names(d)
            new_props = prop_names(newd)
            try:
                ka = ", ".join("%s = %s" % (p.name, fg.conv(p.name, p.type, "k", True)) for p in newd.params if p.name in old_props)
                oa = ", ".join("%s = %s" % (p.name, fg.conv(p.name, p.type, "o", True)) for p in d.params if p.name in new_props)
            except NotImplementedError as e:
                g.report["hand"].append(full + " " + str(e))
                continue
            missing = [p.name for p in newd.params if p.name not in old_props and not p.default] + [p.name for p in d.params if p.name not in new_props and not p.default]
            if missing:
                g.report["hand"].append("%s missing %s" % (full, missing))
                continue
            imports |= {i for i in fg.imports if i.startswith(NEW)}
            if "object" in d.mods:
                continue
            lines.append("public fun %s%s%s.toKit(): %s%s = KitCompat.kit(this) { %s(%s) }" % (gen, o, var, n, var, n, ka))
            lines.append("public fun %s%s%s.toOld(): %s%s = KitCompat.old(this) { %s(%s) }" % (gen, n, var, o, var, o, oa))
    return imports, lines


def star(name, info):
    return name + ("<*>" if info["decl"].type_params else "")


def prop_names(d):
    names = {p.name for p in d.params if "val" in p.mods or "var" in p.mods}
    for m in class_members(d)[1]:
        if m.kind in ("val", "var") and m.visibility == "public":
            names.add(m.name)
    return names


SHIM_IMPORT = re.compile(r"org\.polyfrost\.oneconfig\.api\.(ui\.v1\.(a11y|components|theme|page|internal\.compat)\.|ui\.v1\.[A-Z]|notifications\.v1\.)")
OPERATORS = {"getValue", "setValue", "provideDelegate"}
IMPORT_GROUPS = ("java.", "javax.", "kotlin.")


def import_order(i):
    if " as " in i:
        return (len(IMPORT_GROUPS) + 1, i)
    return (next((n + 1 for n, g in enumerate(IMPORT_GROUPS) if i.startswith(g)), 0), i)


def write_file(path, file_ann, pkg, imports, decls, shim_imports=True):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    head = "\n".join(file_ann)
    body = "\n\n".join(decls)
    lines = body.split("\n")
    for idx in range(len(lines) - 1, -1, -1):
        # suppressions copied from the old kit carry no reason of their own
        if lines[idx].strip() == SUPPRESS_DEPRECATION.split("\n")[1].replace("@file:", "@") and not (idx and lines[idx - 1].strip().startswith("//")):
            lines.insert(idx, lines[idx][:len(lines[idx]) - len(lines[idx].lstrip())] + SUPPRESS_DEPRECATION.split("\n")[0])
    body = "\n".join(lines)
    words = set(re.findall(r"\w+\b(?!\s*:(?!:))", body + head))
    kept = set()
    for i in imports:
        name = i.split(" as ")[-1].split(".")[-1].strip()
        if shim_imports and i.startswith("org.polyfrost.oneconfig.") and not SHIM_IMPORT.match(i):
            continue
        if name in words or (name in OPERATORS and " by " in body):
            kept.add(i)
    text = (head + "\n\n" if head else "") + "package " + pkg + "\n\n"
    text += "\n".join("import " + i for i in sorted(kept, key=import_order)) + "\n\n"
    text += body + "\n"
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--repo", default=os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "..")))
    ap.add_argument("--design-ui", required=True)
    ap.add_argument("--out", default=None)
    ap.add_argument("--base", default=None)
    a = ap.parse_args()
    here = os.path.dirname(os.path.abspath(__file__))
    out = a.out or os.path.join(here, "..", "src", "main", "kotlin")
    new_files = load_new(a.design_ui)
    old_files = load_old(a.repo, resolve_base(a.repo, a.base), set(new_files))
    g = Gen(old_files, new_files)
    hand_dir = os.path.join(here, "hand")
    hand_files = {}
    for f in glob.glob(os.path.join(hand_dir, "**", "*.kt"), recursive=True):
        rel = os.path.relpath(f, hand_dir).replace(os.sep, "/")
        hand_files[rel] = open(f, encoding="utf-8").read()
    base_old = os.path.join(out, *OLD.split("."))
    shutil.rmtree(base_old, ignore_errors=True)
    written = set()
    for rel, (pkg, imports, fann, decls) in sorted(old_files.items()):
        fg = FileGen(g, rel, pkg, imports, fann)
        hand = hand_files.pop(rel, None)
        hand_decls = []
        if hand:
            hp, himps, hfann, hds = parse_file(hand)
            fg.imports |= set(himps)
            fg.file_ann += [a for a in hfann if a not in fg.file_ann and not a.startswith("@file:Suppress")]
            hand_decls = [(hand_key(d), d.name, fg.deprecated(d, d.text)) for d in hds]
        decls_out = fg.render(decls, hand_decls)
        ann = fg.file_ann + [SUPPRESS_DEPRECATION]
        write_file(os.path.join(base_old, *rel.split("/")), ann, pkg, fg.imports, decls_out)
        written.add(rel)
    imports, lines = conversions(g)
    lines = [('@Deprecated("%s")\n' % LEGACY + l) if re.match(r"(?:@[^\n]*\n)*public ", l) else l for l in lines]
    write_file(os.path.join(base_old, "internal", "compat", "Conversions.kt"),
               ["@file:OptIn(ExperimentalOneConfigUiApi::class, ExperimentalDesignUiApi::class)", SUPPRESS_DEPRECATION],
               COMPAT, imports | {OLD + ".ExperimentalOneConfigUiApi", NEW + ".ExperimentalDesignUiApi"}, lines)
    for rel, text in hand_files.items():
        path = os.path.join(out, *rel.split("/")) if rel.startswith("org/") else os.path.join(base_old, *rel.split("/"))
        hp, himps, hfann, hds = parse_file(text)
        ann = [a for a in hfann if not a.startswith("@file:Suppress")] + [SUPPRESS_DEPRECATION]
        write_file(path, ann, hp, set(himps), [deprecate_plain(d) for d in hds], shim_imports=False)
    r = g.report
    print("forwarded %d, kept %d, hand types %d, deprecated %d" % (r["forwarded"], len(r["kept"]), len(r["hand"]), r["deprecated"]))
    for k in r["kept"]:
        print("  kept", k)
    for k in r["hand"]:
        print("  hand", k)


if __name__ == "__main__":
    main()
