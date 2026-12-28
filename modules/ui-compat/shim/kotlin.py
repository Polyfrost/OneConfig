import re

OPEN = {"(": ")", "[": "]", "{": "}"}
CLOSE = {")", "]", "}"}


def strip_comments(text):
    out = []
    i, n = 0, len(text)
    while i < n:
        c = text[i]
        if text.startswith("//", i):
            j = text.find("\n", i)
            end = n if j < 0 else j
            # a comment on its own line that says why the next line suppresses a warning stays with it
            if not text[text.rfind("\n", 0, i) + 1:i].strip() and "@Suppress" in text[end:text.find("\n", end + 1) if end < n else n]:
                out.append(text[i:end])
            i = end
            continue
        if text.startswith("/*", i):
            depth, i = 1, i + 2
            while i < n and depth:
                if text.startswith("/*", i):
                    depth, i = depth + 1, i + 2
                elif text.startswith("*/", i):
                    depth, i = depth - 1, i + 2
                else:
                    i += 1
            continue
        if c == '"' or c == "'":
            j = skip_string(text, i)
            out.append(text[i:j])
            i = j
            continue
        out.append(c)
        i += 1
    return "".join(out)


def skip_string(text, i):
    if text.startswith('"""', i):
        j = i + 3
        while j < len(text):
            if text.startswith('"""', j):
                j += 3
                while j < len(text) and text[j] == '"':
                    j += 1
                return j
            if text.startswith("${", j):
                j = match(text, j + 1) + 1
                continue
            j += 1
        return j
    q = text[i]
    j = i + 1
    while j < len(text):
        c = text[j]
        if c == "\\":
            j += 2
            continue
        if q == '"' and text.startswith("${", j):
            j = match(text, j + 1) + 1
            continue
        if c == q:
            return j + 1
        j += 1
    return j


def match(text, i):
    stack = [OPEN[text[i]]]
    j = i + 1
    while j < len(text):
        c = text[j]
        if c == '"' or c == "'":
            j = skip_string(text, j)
            continue
        if c in OPEN:
            stack.append(OPEN[c])
        elif c in CLOSE:
            if stack and stack[-1] == c:
                stack.pop()
                if not stack:
                    return j
        j += 1
    raise ValueError("unbalanced at %d: %s" % (i, text[i:i + 80]))


def angle_match(text, i):
    depth = 0
    j = i
    while j < len(text):
        c = text[j]
        if c in "([{":
            j = match(text, j) + 1
            continue
        if c == "<":
            depth += 1
        elif c == ">" and text[j - 1] != "-":
            depth -= 1
            if depth == 0:
                return j
        j += 1
    raise ValueError("unbalanced angle")


def split_top(text, sep=","):
    parts, depth_angle, start, j = [], 0, 0, 0
    while j < len(text):
        c = text[j]
        if c == '"' or c == "'":
            j = skip_string(text, j)
            continue
        if c in OPEN:
            j = match(text, j) + 1
            continue
        if c == "<" and re.match(r"<\s*[A-Za-z@*(]", text[j:j + 3]) and re.search(r"[A-Za-z0-9_>?]\s*$", text[:j]):
            try:
                k = angle_match(text, j)
                if "\n" not in text[j:k] or True:
                    j = k + 1
                    continue
            except ValueError:
                pass
        if text.startswith(sep, j):
            parts.append(text[start:j])
            start = j + len(sep)
            j = start
            continue
        j += 1
    parts.append(text[start:])
    return [p.strip() for p in parts if p.strip()]


def find_top(text, pred, start=0):
    j = start
    while j < len(text):
        c = text[j]
        if c == '"' or c == "'":
            j = skip_string(text, j)
            continue
        r = pred(text, j)
        if r:
            return j
        if c in OPEN:
            j = match(text, j) + 1
            continue
        j += 1
    return -1


DECL_START = re.compile(
    r"(@|public\b|private\b|internal\b|protected\b|fun\b|val\b|var\b|class\b|object\b|enum\b|sealed\b|data\b|abstract\b|open\b|"
    r"const\b|inline\b|typealias\b|interface\b|operator\b|override\b|import\b|package\b|annotation\b|value\b|infix\b|suspend\b|"
    r"lateinit\b|inner\b|companion\b|init\b|constructor\b|final\b|tailrec\b|external\b)"
)


def split_decls(body):
    lines = body.split("\n")
    decls, cur = [], []
    pending_ann = False
    text_so_far = ""
    depth_ok = True
    for line in lines:
        starts = line[:1] not in ("", " ", "\t", ")", "}", "]", ".", "?", ":") and DECL_START.match(line)
        if starts and depth_ok and cur and not pending_ann:
            decls.append("\n".join(cur))
            cur = []
        if not line.strip() and not cur:
            continue
        cur.append(line)
        depth_ok = depth_ok_after(cur)
        if line.strip():
            pending_ann = depth_ok and only_annotations("\n".join(cur))
    if cur:
        decls.append("\n".join(cur))
    return [d.strip("\n") for d in decls if d.strip()]


def only_annotations(text):
    i = skip_ws(text, 0)
    while i < len(text):
        if text.startswith("//", i):
            i = skip_ws(text, text.find("\n", i) + 1 or len(text))
            continue
        if text[i] != "@":
            return False
        try:
            _, i = read_annotation(text, i)
        except Exception:
            return False
        i = skip_ws(text, i)
    return True


def depth_ok_after(lines):
    text = "\n".join(lines)
    depth, j = 0, 0
    while j < len(text):
        c = text[j]
        if c == '"' or c == "'":
            j = skip_string(text, j)
            continue
        if c in OPEN:
            depth += 1
        elif c in CLOSE:
            depth -= 1
        j += 1
    return depth == 0


MODIFIERS = {
    "public", "private", "internal", "protected", "abstract", "open", "final", "sealed", "data", "enum", "annotation",
    "inline", "const", "operator", "override", "infix", "suspend", "lateinit", "inner", "companion", "value", "tailrec",
    "external", "fun", "noinline", "crossinline", "vararg",
}


class Decl:
    def __init__(self, text):
        self.text = text
        self.annotations = []
        self.mods = []
        self.kind = None
        self.name = None
        self.type_params = ""
        self.receiver = None
        self.params_text = None
        self.params = []
        self.ret = None
        self.body = None
        self.rest = ""
        self.header = ""
        self.class_body = None
        self.supers = ""
        self.ctor_mods = ""
        self.accessors = ""
        self.where = ""
        parse_decl(self)

    @property
    def visibility(self):
        for v in ("private", "internal", "protected", "public"):
            if v in self.mods:
                return v
        return "public"

    def ann(self, name):
        return any(re.match(r"@" + name + r"\b", a) for a in self.annotations)

    def __repr__(self):
        return "<%s %s %s>" % (self.kind, self.name, self.visibility)


def read_annotation(text, i):
    m = re.match(r"@([\w.]+:)?[\w.]+", text[i:])
    j = i + m.end()
    if j < len(text) and text[j] == "(":
        j = match(text, j) + 1
    return text[i:j], j


def skip_ws(text, i):
    while i < len(text) and text[i] in " \t\r\n":
        i += 1
    return i


def parse_decl(d):
    t = d.text
    i = skip_ws(t, 0)
    while True:
        i = skip_ws(t, i)
        if t.startswith("//", i):
            i = t.find("\n", i) + 1 or len(t)
            continue
        if i < len(t) and t[i] == "@":
            a, i = read_annotation(t, i)
            d.annotations.append(a)
            continue
        m = re.match(r"[A-Za-z_]\w*", t[i:])
        if not m:
            break
        w = m.group(0)
        if w in MODIFIERS and w != "fun":
            if w == "companion" and re.match(r"companion\s+object", t[i:]):
                d.mods.append(w)
                i += m.end()
                continue
            d.mods.append(w)
            i += m.end()
            continue
        break
    m = re.match(r"(fun\s+interface|fun|val|var|class|interface|object|typealias|init|constructor)\b", t[i:])
    if not m:
        d.kind = "unknown"
        return
    d.kind = m.group(1).replace("fun interface", "funinterface").replace(" ", "")
    if d.kind == "funinterface":
        d.kind = "interface"
        d.mods.append("fun")
    i = skip_ws(t, i + m.end())
    if d.kind in ("fun", "val", "var"):
        if t[i] == "<":
            k = angle_match(t, i)
            d.type_params = t[i:k + 1]
            i = skip_ws(t, k + 1)
        j = i
        stop = {"fun": "(", "val": ":=\n", "var": ":=\n"}[d.kind]
        while j < len(t) and t[j] not in stop:
            if t[j] == "<":
                j = angle_match(t, j) + 1
                continue
            if t[j] == "(" and d.kind != "fun":
                j = match(t, j) + 1
                continue
            if t[j] == " " and d.kind != "fun":
                break
            j += 1
        if d.kind == "fun" and t[i] == "(":
            k = match(t, i)
            j = t.index("(", k + 1)
        name_part = t[i:j].strip()
        k = last_dot(name_part)
        if k >= 0:
            d.receiver, d.name = name_part[:k], name_part[k + 1:]
        else:
            d.name = name_part
        i = j
        if d.kind == "fun":
            k = match(t, i)
            d.params_text = t[i + 1:k]
            d.params = [Param(p) for p in split_top(d.params_text)]
            i = k + 1
        rest = t[i:]
        if d.kind == "fun":
            m2 = re.match(r"\s*:", rest)
            if m2:
                p = m2.end()
                e = find_top(rest, lambda s, q: s[q] == "{" or (s[q] == "=" and s[q - 1] not in "<>!=-" and s[q + 1:q + 2] != "=") or s.startswith(" where ", q), p)
                e = len(rest) if e < 0 else e
                d.ret = rest[p:e].strip()
                rest = rest[e:]
            if rest.lstrip().startswith("where"):
                e = find_top(rest, lambda s, q: s[q] == "{" or s[q] == "=")
                d.where = rest[:e].strip()
                rest = rest[e:]
            d.body = rest.strip()
        else:
            m2 = re.match(r"\s*:", rest)
            if m2:
                p = m2.end()
                e = find_top(rest, lambda s, q: (s[q] == "=" and s[q - 1] not in "<>!=-" and s[q + 1:q + 2] != "=") or s[q] == "\n" or s.startswith(" by ", q) or s.startswith(" get(", q) or s.startswith(" set(", q) or s.startswith(" @", q), p)
                e = len(rest) if e < 0 else e
                d.ret = rest[p:e].strip()
                rest = rest[e:]
            d.body = rest.strip()
        return
    if d.kind in ("class", "interface", "object", "typealias"):
        if d.kind == "object" and "companion" in d.mods and not re.match(r"[A-Za-z_]", t[i:i + 1]):
            d.name = "Companion"
        else:
            m = re.match(r"[A-Za-z_]\w*", t[i:])
            d.name = m.group(0)
            i += m.end()
        if i < len(t) and t[i] == "<":
            k = angle_match(t, i)
            d.type_params = t[i:k + 1]
            i = k + 1
        if d.kind == "typealias":
            d.body = t[i:].strip()
            return
        e = find_top(t, lambda s, q: s[q] == "{", i)
        head = t[i:e] if e >= 0 else t[i:]
        d.header = head
        m = re.match(r"\s*((?:@\w+\s*)*(?:public|private|internal|protected)?\s*(?:@\w+\s*)*constructor\s*)?\(", head)
        if m:
            d.ctor_mods = (m.group(1) or "").strip()
            p0 = m.end() - 1
            k = match(head, p0)
            d.params_text = head[p0 + 1:k]
            d.params = [Param(p) for p in split_top(d.params_text)]
            head = head[k + 1:]
        m = re.match(r"\s*:\s*(.*)$", head, re.S)
        if m:
            d.supers = m.group(1).strip()
        if e >= 0:
            k = match(t, e)
            d.class_body = t[e + 1:k]
        return
    d.body = t[i:]


def last_dot(s):
    depth = 0
    for k in range(len(s) - 1, -1, -1):
        c = s[k]
        if c in ">)":
            depth += 1
        elif c in "<(":
            depth -= 1
        elif c == "." and depth == 0:
            return k
    return -1


class Param:
    def __init__(self, text):
        self.text = text
        self.annotations = []
        self.mods = []
        t = text.strip()
        i = 0
        while True:
            i = skip_ws(t, i)
            if t.startswith("//", i):
                i = t.find("\n", i) + 1 or len(t)
                continue
            if t[i] == "@":
                a, i = read_annotation(t, i)
                self.annotations.append(a)
                continue
            m = re.match(r"(vararg|noinline|crossinline|val|var|public|private|internal|protected|override|open)\b(?=\s+[A-Za-z_@`])", t[i:])
            if m:
                self.mods.append(m.group(1))
                i += m.end()
                continue
            break
        m = re.match(r"([A-Za-z_]\w*|`[^`]+`)\s*:", t[i:])
        self.name = m.group(1)
        i += m.end()
        e = find_top(t, lambda s, q: s[q] == "=" and s[q - 1] not in "<>!=-" and s[q + 1:q + 2] not in ("=", ">"), i)
        if e >= 0:
            self.type = t[i:e].strip()
            self.default = t[e + 1:].strip()
        else:
            self.type = t[i:].strip()
            self.default = None

    @property
    def vararg(self):
        return "vararg" in self.mods

    def __repr__(self):
        return "%s: %s%s" % (self.name, self.type, " = " + self.default if self.default else "")


def parse_file(text):
    text = strip_comments(text.replace("\r\n", "\n"))
    pkg = re.search(r"^package\s+([\w.]+)", text, re.M).group(1)
    imports = re.findall(r"^import\s+([\w.]+(?:\s+as\s+\w+)?)", text, re.M)
    file_ann = re.findall(r"^@file:.*$", text, re.M)
    body_start = 0
    for m in re.finditer(r"^(package|import)\s.*$", text, re.M):
        body_start = m.end()
    decls = [Decl(d) for d in split_decls(text[body_start:])]
    return pkg, imports, file_ann, decls


def dedent(body):
    lines = body.split("\n")
    out = []
    for l in lines:
        out.append(l[4:] if l.startswith("    ") else l.lstrip() if not l.strip() else l)
    return "\n".join(out)


def class_members(d):
    if d.class_body is None:
        return [], []
    body = dedent(d.class_body.strip("\n"))
    entries = []
    if "enum" in d.mods:
        e = find_top(body, lambda s, q: s[q] == ";")
        head = body if e < 0 else body[:e]
        entries = split_top(head)
        body = "" if e < 0 else body[e + 1:]
    return entries, [Decl(x) for x in split_decls(body)]
