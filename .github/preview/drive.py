import base64
import io
import json
import os
import re
import sys
import time
import urllib.request
from collections import Counter

from PIL import Image

URL = 'http://127.0.0.1:25599/mcp'
SCALE = int(os.environ['SCALE'])
GAME = int(os.environ['GAME'])
sid = None
n = 0


def rpc(method, params):
    global sid, n
    n += 1
    headers = {'Content-Type': 'application/json', 'Accept': 'application/json, text/event-stream'}
    if sid:
        headers['Mcp-Session-Id'] = sid
    body = json.dumps({'jsonrpc': '2.0', 'id': n, 'method': method, 'params': params}).encode()
    r = urllib.request.urlopen(urllib.request.Request(URL, body, headers), timeout=200)
    sid = r.headers.get('Mcp-Session-Id', sid)
    b = r.read().decode()
    if b.startswith(('event', 'data', 'id:')):
        b = [l[5:] for l in b.splitlines() if l.startswith('data:')][-1]
    return json.loads(b) if b else {}


def dead():
    try:
        return open(f'/proc/{GAME}/stat').read().split()[2] == 'Z'
    except OSError:
        return True


def wait_up():
    end = time.time() + 1200
    while time.time() < end and not dead():
        try:
            rpc('initialize', {'protocolVersion': '2025-03-26', 'capabilities': {}, 'clientInfo': {'name': 'c', 'version': '1'}})
            return
        except Exception:
            time.sleep(5)
    sys.exit(3)


def raw(tool, **a):
    r = rpc('tools/call', {'name': tool, 'arguments': a})
    return r.get('result', r)


def call(tool, **a):
    res = raw(tool, **a)
    text = ' '.join(c.get('text', '') for c in res.get('content', []) if c['type'] == 'text')
    if res.get('isError') or 'error' in res:
        print('ERR', tool, a, (text or str(res))[:500])
    return text


def shot(name):
    for c in raw('screenshot', max_width=8000).get('content', []):
        if c['type'] == 'image':
            data = base64.b64decode(c['data'])
            open(f'shots/{name}-s{SCALE}.png', 'wb').write(data)
            return Image.open(io.BytesIO(data)).convert('RGB')
    sys.exit('no screenshot')


def kind(p):
    r, g, b = p
    if r > 235 and b > 235 and g < 20:
        return 'M'
    if g > 235 and r < 20 and b < 20:
        return 'G'
    if r > 235 and g > 235 and b > 235:
        return 'W'
    if b > 235 and r < 20 and g < 20:
        return 'B'
    return '.'


def runs(line):
    out = []
    for c in line:
        if out and out[-1][0] == c:
            out[-1][1] += 1
        else:
            out.append([c, 1])
    return out


def measure(img, label):
    w, h = img.size
    px = img.load()
    cx, cy, blue, white = Counter(), Counter(), [], []
    for y in range(h):
        for x in range(w):
            k = kind(px[x, y])
            if k in 'MG':
                cx[x] += 1
                cy[y] += 1
            elif k == 'B':
                blue.append((x, y))
            elif k == 'W':
                white.append((x, y))
    cols = [x for x in cx if cx[x] > 40]
    rows = [y for y in cy if cy[y] > 40]
    if not cols or not rows:
        print(label, 'NO CHECKERBOARD')
        return None
    x0, x1, y0, y1 = min(cols), max(cols) + 1, min(rows), max(rows) + 1
    print(label, f'image {w}x{h} visible checker x {x0}..{x1} ({x1 - x0}px) y {y0}..{y1} ({y1 - y0}px)')
    mx, my = x0 + (x1 - x0) * 6 // 10, y0 + (y1 - y0) * 6 // 10
    for name, line in (('columns', [kind(px[x, my]) for x in range(x0, x1)]), ('rows', [kind(px[mx, y]) for y in range(y0, y1)])):
        r = runs(line)
        widths = dict(sorted(Counter(c for k, c in r[1:-1] if k in 'MG').items()))
        print(f'  {name}: interior widths {widths} impure px {sum(c for k, c in r if k == ".")} first {r[0]} last {r[-1]}')
    corners = [kind(px[x, y]) for x, y in ((x0, y0), (x1 - 1, y0), (x0, y1 - 1), (x1 - 1, y1 - 1))]
    print('  bounding-box corners (dot = outside the rounded clip):', corners)
    near = [p for p in blue if x0 - 4 <= p[0] < x0 + 20 * SCALE and y0 - 4 <= p[1] < y0 + 20 * SCALE]
    if near:
        bx, by = [p[0] for p in near], [p[1] for p in near]
        print(f'  scissor square offset {min(bx) - x0},{min(by) - y0} size {max(bx) - min(bx) + 1}x{max(by) - min(by) + 1}')
    return (x0, y0, x1, y1), white


def surface():
    base = 'org.polyfrost.oneconfig.internal.ui.compose.ConfigPreviewContent.INSTANCE.surfaces[0]'
    out = call('eval', code=base, fields=True)
    print('  surface', ' '.join(out.split())[:700])
    size = [call('eval', code=base + '.offscreen.width'), call('eval', code=base + '.offscreen.height')]
    print('  offscreen', ' '.join(' '.join(size).split()))


wait_up()
call('wait_ticks', ticks=100)
print(call('window_resize', width=1280, height=720, center=False))
call('wait_ticks', ticks=20)
configs = call('oneconfig_configs')
print(configs[:1500])
print(call('oneconfig_open', page='test_mod.json'))
time.sleep(15)
call('mouse_move', x=1, y=1)
time.sleep(3)
box = None
for i, shrink in enumerate((0, 7, 1, 1, 1)):
    if shrink:
        x0, y0, x1, y1 = box
        sx, sy = (x0 + 8) / SCALE, (y0 + 8) / SCALE
        call('mouse_drag', from_x=sx, from_y=sy, to_x=sx + shrink / SCALE, to_y=sy + shrink / SCALE, steps=2)
        call('mouse_move', x=1, y=1)
        time.sleep(4)
    found = measure(shot(f'checker-{i}'), f'[size {i}]')
    if not found:
        sys.exit(1)
    box = found[0]
    surface()

for w, h in ((1101, 651), (1395, 803), (1280, 720)):
    print(call('window_resize', width=w, height=h, center=False))
    time.sleep(6)
    call('mouse_move', x=1, y=1)
    time.sleep(2)
    found = measure(shot(f'window-{w}x{h}'), f'[window {w}x{h}]')
    if not found:
        sys.exit(1)
    box = found[0]
    surface()

x0, y0, x1, y1 = box
for i, (fx, fy) in enumerate(((0.25, 0.25), (0.75, 0.25), (0.25, 0.75), (0.75, 0.75))):
    gx, gy = int((x0 + (x1 - x0) * fx) / SCALE), int((y0 + (y1 - y0) * fy) / SCALE)
    call('mouse_move', x=gx, y=gy)
    time.sleep(3)
    found = measure(shot(f'mouse-{i}'), f'[mouse {i}]')
    white = [p for p in found[1] if abs(p[0] - gx * SCALE) < 4 * SCALE and abs(p[1] - gy * SCALE) < 4 * SCALE]
    if white:
        wx, wy = min(p[0] for p in white), min(p[1] for p in white)
        print(f'  cursor at {gx * SCALE},{gy * SCALE} px, preview mouse pixel from {wx},{wy}: off by {wx - gx * SCALE},{wy - gy * SCALE} px')
    else:
        print('  no mouse pixel near cursor')

call('mouse_move', x=1, y=1)
ids = [c for c in re.findall(r'"id"\s*:\s*"([^"]*)"', configs) if 'crosshair' in c.lower()]
print('crosshair configs', ids)
if ids:
    print(call('oneconfig_open', page=ids[0]))
    time.sleep(15)
    shot('polycrosshair')
    surface()
print('DONE')
call('game_quit')
