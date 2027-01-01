import json
import os
import re
import sys
import time
import urllib.request

URL = 'http://127.0.0.1:25599/mcp'
RUN = int(os.environ['RUN'])
LEGACY = os.environ['NODE'].startswith('1.8.9')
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


wait_up()
call('wait_ticks', ticks=100)
if RUN == 1:
    print('set', call('eval', code='options.guiScale = 1' if LEGACY else 'options.guiScale().set(1)'))
    print('save', call('eval', code='options.save()'))
else:
    print('guiScale after restart', call('eval', code='options.guiScale' if LEGACY else 'options.guiScale().get()'))
time.sleep(2)
print('DONE')
call('game_quit')
