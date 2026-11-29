#!/usr/bin/env python3
"""Autoriza tu cuenta de Spotify para la tarjeta "Sonando" de GameNight (copia del script de Vesper) (flujo PKCE, sin secreto).

Uso:  python3 tools/spotify_auth.py <CLIENT_ID>

Abre el navegador para que aceptes el permiso (solo lectura de lo que suena) y guarda el resultado en
~/.gamenight/spotify.json (fuera del repositorio, permisos 600). Después ese archivo se envía a cada TV por ADB:
  adb -s <ip>:5555 push ~/.gamenight/spotify.json /sdcard/Android/data/com.gamenight.tv/files/spotify.json
La app lo guarda en su almacenamiento interno y borra el archivo enviado. El token nunca va al APK ni a GitHub.

En el panel de Spotify (https://developer.spotify.com/dashboard) la app debe tener este Redirect URI exacto:
  http://127.0.0.1:8888/callback
"""
import base64, hashlib, http.server, json, os, secrets, sys, threading, urllib.parse, urllib.request, webbrowser

PORT = 8888
REDIRECT = f"http://127.0.0.1:{PORT}/callback"
SCOPE = "user-read-playback-state user-read-currently-playing"


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    client_id = sys.argv[1].strip()
    verifier = base64.urlsafe_b64encode(secrets.token_bytes(64)).rstrip(b"=").decode()
    challenge = base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).rstrip(b"=").decode()
    state = secrets.token_urlsafe(16)
    result = {}
    done = threading.Event()

    class Handler(http.server.BaseHTTPRequestHandler):
        def do_GET(self):
            q = urllib.parse.parse_qs(urllib.parse.urlparse(self.path).query)
            if urllib.parse.urlparse(self.path).path != "/callback":
                self.send_response(404); self.end_headers(); return
            result["code"] = (q.get("code") or [None])[0]
            result["error"] = (q.get("error") or [None])[0]
            result["ok_state"] = (q.get("state") or [None])[0] == state
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.end_headers()
            self.wfile.write("<h2>Listo. Ya puedes cerrar esta pestaña y volver a la terminal.</h2>".encode())
            done.set()

        def log_message(self, *a):
            pass

    server = http.server.HTTPServer(("127.0.0.1", PORT), Handler)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    url = "https://accounts.spotify.com/authorize?" + urllib.parse.urlencode({
        "client_id": client_id, "response_type": "code", "redirect_uri": REDIRECT,
        "scope": SCOPE, "state": state, "code_challenge_method": "S256", "code_challenge": challenge,
    })
    print("Abriendo el navegador para autorizar Spotify…")
    webbrowser.open(url)
    if not done.wait(300):
        sys.exit("Se agotó el tiempo (5 min) sin recibir la autorización.")
    server.shutdown()
    if result.get("error") or not result.get("code") or not result.get("ok_state"):
        sys.exit(f"No se autorizó: {result.get('error') or 'respuesta inválida'}")
    body = urllib.parse.urlencode({
        "grant_type": "authorization_code", "code": result["code"], "redirect_uri": REDIRECT,
        "client_id": client_id, "code_verifier": verifier,
    }).encode()
    with urllib.request.urlopen(urllib.request.Request("https://accounts.spotify.com/api/token", body)) as r:
        tokens = json.load(r)
    os.makedirs(os.path.expanduser("~/.gamenight"), mode=0o700, exist_ok=True)
    path = os.path.expanduser("~/.gamenight/spotify.json")
    with open(path, "w") as f:
        json.dump({"client_id": client_id, "refresh_token": tokens["refresh_token"]}, f)
    os.chmod(path, 0o600)
    print(f"Autorización guardada en {path}")


if __name__ == "__main__":
    main()
