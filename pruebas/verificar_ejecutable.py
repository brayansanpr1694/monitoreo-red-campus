"""Arranca un servidor de prueba propio y lo detiene al terminar."""
from pathlib import Path
import os
import re
import subprocess
import sys
import time

root = Path(__file__).resolve().parents[1]
log_path = root / 'backend/target/prueba-api.log'
with log_path.open('w', encoding='utf-8') as log:
    process = subprocess.Popen(['java', '-jar', 'target/pulso-campus-0.2.0.jar', '--server.port=0'],
                               cwd=root / 'backend', stdout=log, stderr=subprocess.STDOUT)
    try:
        limit = time.monotonic() + 40
        port = None
        while time.monotonic() < limit:
            text = log_path.read_text(encoding='utf-8', errors='replace')
            found = re.search(r'Tomcat started on port (\d+)', text)
            if found:
                port = found.group(1)
                break
            if process.poll() is not None:
                raise RuntimeError(text[-4000:])
            time.sleep(0.25)
        if not port:
            raise RuntimeError('No se confirmó el arranque del servidor')
        env = dict(os.environ)
        env['NO_PROXY'] = '127.0.0.1,localhost'
        result = subprocess.run([sys.executable, str(root/'pruebas/comprobar_api.py'), '--base', 'http://127.0.0.1:'+port],
                                env=env, text=True, capture_output=True)
        print(result.stdout)
        if result.returncode:
            print(result.stderr)
            sys.exit(result.returncode)
    finally:
        process.terminate()
        try:
            process.wait(timeout=10)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait()
