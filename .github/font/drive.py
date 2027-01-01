import base64
import json
import os
import re
import shutil
import sys
import time
import urllib.request

URL = 'http://127.0.0.1:25599/mcp'
RUN = int(os.environ['RUN'])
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


def ev(code):
    return ' '.join(call('eval', code=code).split())


def shot(name):
    for c in raw('screenshot', max_width=8000).get('content', []):
        if c['type'] == 'image':
            open(f'shots/{name}.png', 'wb').write(base64.b64decode(c['data']))


def scene(name):
    time.sleep(3)
    shot(name)
    call('key_press', key='tab', action='down')
    time.sleep(3)
    shot(name + '-tab')
    call('key_press', key='tab', action='up')


HUDS = 'org.polyfrost.oneconfig.api.hud.v1.HudManager.activeInstances'


def huds():
    n = int(re.findall(r'\d+', ev(HUDS + '.size()'))[-1])
    ev(f'let huds = new java.util.ArrayList({HUDS})')
    for i in range(n):
        print('  ', ev(f'huds.get({i}).getClass().getSimpleName()'), ev(f'huds.get({i}).getFont().name()'), ev(f'huds.get({i}).getPoppinsFontName()'))
    return n


wait_up()
call('wait_ticks', ticks=100)
call('window_resize', width=1280, height=720, center=False)
if RUN == 1:
    print(call('world_create', name='fontcheck')[:200])
    time.sleep(10)
    for c in ('objectives add Sphinx dummy', 'objectives setdisplay sidebar Sphinx', 'objectives setdisplay list Sphinx', 'players set Quartz Sphinx 3', 'players set Judge Sphinx 2', 'players set Vow Sphinx 1'):
        print(call('command_run', command='scoreboard ' + c)[:160])
    count = huds()
    scene('default')
    for _ in range(5):
        print('perf without a family', call('perf_capture', seconds=15)[:900])
    fonts = 'org.polyfrost.oneconfig.internal.ui.themes.UiFonts.INSTANCE'
    folder = ev(f'new java.io.File(java.lang.String.valueOf({fonts}.folder)).getAbsolutePath()')
    print('folder', folder)
    m = re.search(r'(/[^"]*fonts)', folder)
    if m:
        folder = m.group(1)
    else:
        import glob
        folder = [d for d in glob.glob('minecraft/**/OneConfig', recursive=True) if '/run/' in d][0] + '/fonts'
    os.makedirs(folder, exist_ok=True)
    shutil.copy('/tmp/nunito.ttf', folder + '/Nunito.ttf')
    print('fonts in', folder, ev(fonts + '.rescan()'))
    time.sleep(3)
    for i in range(count):
        ev(f'huds.get({i}).setFontFamily("Nunito")')
    time.sleep(5)
    print('with a family')
    huds()
    scene('family')
    for _ in range(5):
        print('perf with a family', call('perf_capture', seconds=15)[:900])
    for i in range(count):
        ev(f'huds.get({i}).save()')
    ev('org.polyfrost.oneconfig.api.config.v1.ConfigManager.active().saveAll()')
else:
    worlds = call('world_list')
    print('worlds', worlds[:400])
    world = re.search(r'"id":\s*"([^"]+)"', worlds).group(1)
    for join in range(6):
        call('world_open', id=world)
        for i in range(6):
            shot(f'join-{join}-{i}')
        if join < 5:
            call('world_leave')
            time.sleep(3)
    time.sleep(10)
    print('after a restart')
    huds()
    scene('restart')
print('DONE')
call('game_quit')
