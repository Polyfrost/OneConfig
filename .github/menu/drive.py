import base64
import io
import json
import os
import sys
import time
import urllib.request

from PIL import Image, ImageChops, ImageStat

URL = 'http://127.0.0.1:25599/mcp'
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


def picture(name=None):
    for c in raw('screenshot', max_width=640).get('content', []):
        if c['type'] == 'image':
            data = base64.b64decode(c['data'])
            if name:
                open(f'shots/{name}.png', 'wb').write(data)
            im = Image.open(io.BytesIO(data)).convert('L')
            w, h = im.size
            return im.crop((w // 4, h // 4, w * 3 // 4, h * 3 // 4))
    return None


def off(a, b):
    return round(ImageStat.Stat(ImageChops.difference(a, b)).mean[0], 1)


def ev(code):
    return ' '.join(call('eval', code=code).split())


UI = 'org.polyfrost.oneconfig.internal.ui.compose.impls.OneConfigUIScreen'
NAV = UI + '.shell.navigation'
ROUTE = 'org.polyfrost.oneconfig.internal.ui.navigation.graph.'
DISPLAY = 'org.polyfrost.oneconfig.api.platform.v1.Platform.screen().display'
TREE = 'org.polyfrost.oneconfig.api.config.v1.ConfigManager.active().get("test_mod.json")'
CREATE = 'org.polyfrost.oneconfig.utils.v1.dsl.ScreensKt.createScreen'


def where():
    return f"route {ev(NAV + '.currentRoute.toString()')} back {ev(NAV + '.canGoBack()')} steps {ev(NAV + '.backStack.size()')}"


def frames(label, steady, name):
    start = time.time()
    out = []
    for i in range(7):
        im = picture(f'{name}-{i}')
        out.append(f'{int((time.time() - start) * 1000)}ms:{off(im, steady)}')
    print(f'  {label}:', ' '.join(out))


def cover(name):
    time.sleep(5)
    call('mouse_move', x=1, y=1)
    time.sleep(2)
    steady = picture(name + '-steady')
    print('  steady noise', off(steady, picture()))
    ev('let held = screen')
    print('  opened at', ev('held.openedAt'))
    call('screen_open', screen='options')
    time.sleep(2)
    print('  covered by', ev('screen.getClass().getName()'))
    ev(DISPLAY + '(held)')
    frames('after returning', steady, name + '-return')
    print('  opened at', ev('held.openedAt'), 'same screen', ev('screen == held'))
    return steady


def scenario(name, fn):
    print('##', name)
    try:
        fn()
    except Exception as e:
        print('EXC', type(e).__name__, e)
    ev(DISPLAY + '(null)')
    time.sleep(3)


def shared():
    call('oneconfig_open', page='test_mod.json')
    steady = cover('shared')
    call('screen_close')
    time.sleep(3)
    print('  after closing', ev('screen'))
    call('oneconfig_open', page='test_mod.json')
    frames('after a fresh open', steady, 'shared-open')


def created():
    ev(f'let made = {CREATE}({TREE})')
    ev(DISPLAY + '(made)')
    cover('created')


def editor():
    ev(DISPLAY + '(org.polyfrost.oneconfig.internal.ui.compose.impls.HudEditorUIScreen.Companion.open(false))')
    cover('editor')


def history():
    call('oneconfig_open', page='test-2')
    time.sleep(4)
    print('  fresh open', where())
    ev(NAV + f'.navigate({ROUTE}ProfilesGraph.INSTANCE, true, false)')
    time.sleep(2)
    print('  then Profiles', where())
    ev('let held = screen')
    call('screen_open', screen='options')
    time.sleep(2)
    ev(DISPLAY + '(held)')
    time.sleep(3)
    print('  covered and returned', where())
    ev(NAV + '.back()')
    time.sleep(2)
    print('  back', where())
    ev(NAV + f'.navigate({ROUTE}ProfilesGraph.INSTANCE, true, false)')
    time.sleep(2)
    call('screen_close')
    time.sleep(3)
    print('  closed', ev('screen'))
    call('oneconfig_open', page='test_mod.json')
    time.sleep(4)
    print('  mod opened in a new session', where())
    ev(NAV + '.back()')
    time.sleep(2)
    print('  back', where())


def minimal():
    ev(f'let made = {CREATE}({TREE}, org.polyfrost.oneconfig.api.ui.v1.OneConfigScreenOptions.MINIMAL)')
    ev(DISPLAY + '(made)')
    time.sleep(4)
    print('  without a sidebar', where())


wait_up()
call('wait_ticks', ticks=100)
call('window_resize', width=1280, height=720, center=False)
print(call('world_create')[:300])
time.sleep(10)
for name, fn in (('shared menu', shared), ('createScreen menu', created), ('HUD editor', editor), ('history', history), ('minimal', minimal)):
    scenario(name, fn)
print('DONE')
call('game_quit')
