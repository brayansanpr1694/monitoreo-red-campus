"""Prueba funcional de una instancia local DEMO. No consulta servicios del campus."""
import json
import argparse
import csv
import io
from urllib.request import Request, urlopen
from urllib.error import HTTPError

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--base', default='http://127.0.0.1:8085')
BASE = parser.parse_args().base.rstrip('/')

def call(path, body=None, method=None):
    request = Request(BASE + path, data=None if body is None else json.dumps(body).encode(),
                      headers={'Content-Type': 'application/json'}, method=method)
    with urlopen(request, timeout=5) as response:
        return response.status, response.read().decode('utf-8')

def scenario(value):
    return json.loads(call('/api/demo/scenario', {'scenario': value})[1])

initial=json.loads(call('/api/dashboard')[1])
assert initial['mode']=='DEMO', 'Utiliza una instancia de demostración'
try:
    d=scenario('DNS')
    assert len(d['incidents'])==1 and len(d['incidents'][0]['serviceIds'])==3
    incident=d['incidents'][0]['id']
    ack=json.loads(call(f'/api/incidents/{incident}/acknowledge', method='POST')[1])
    assert ack['acknowledged'] and ack['resolvedAt'] is None
    assert 'DATOS SIMULADOS' in call(f'/api/incidents/{incident}/report')[1]
    assert not scenario('NORMAL')['incidents']
    assert scenario('LATENCY')['incidents'][0]['kind']=='LATENCY'
    assert scenario('PORTAL')['incidents'][0]['serviceIds']==['portal']
    history=json.loads(call('/api/services/portal/history?limit=3')[1])
    assert history['mode']=='DEMO' and history['scenario']=='PORTAL'
    assert len(history['samples'])==3
    exported=call('/api/services/portal/history.csv?limit=2')[1].lstrip('\ufeff')
    rows=list(csv.DictReader(io.StringIO(exported), delimiter=';'))
    assert len(rows)==2 and all(r['modo']=='DEMO' and r['escenario']=='PORTAL' for r in rows)
    assert all(r['tipo']=='HTTP' and '503' in r['detalle'] for r in rows)
    assert all('exportado_en' in r for r in rows)
    for path, status in [('/api/services/missing/history',404),
                         ('/api/services/portal/history?limit=0',400),
                         ('/api/services/portal/history.csv?limit=61',400),
                         ('/api/services/portal/history?limit=abc',400)]:
        try:
            call(path)
            raise AssertionError('Debía rechazar '+path)
        except HTTPError as error:
            assert error.code==status
    try:
        scenario(None)
        raise AssertionError('El escenario nulo debe rechazarse')
    except HTTPError as error:
        assert error.code==400
    print('OK: escenarios, atención, informe, historial JSON/CSV y errores HTTP de la API real')
finally:
    scenario('DNS')
