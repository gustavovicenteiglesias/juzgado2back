"""Run from backend root against the disposable Compose project only."""
import concurrent.futures
from http.cookiejar import CookieJar
import json
import ssl
import time
import urllib.request as http
from urllib.error import HTTPError

origin = "https://localhost:18443"
tls = ssl.create_default_context(cafile="target/lab8/private/local.crt")


class LocalRedirect(http.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        if not newurl.startswith(origin + "/"):
            raise RuntimeError("Non-local redirect")
        return super().redirect_request(req, fp, code, msg, headers, newurl)


def client():
    return http.build_opener(http.ProxyHandler({}), http.HTTPSHandler(context=tls),
                             LocalRedirect(), http.HTTPCookieProcessor(CookieJar()))


def session():
    browser = client()
    with browser.open(origin + "/oauth2/authorization/google", timeout=30) as res:
        print("OIDC", res.url.split("?")[0])
    with browser.open(origin + "/api/auth/me", timeout=15) as res:
        assert "ROLE_ADMIN" in json.load(res)["roles"]
    return browser


def check(job):
    browser, paths = job
    for path in paths:
        start = time.monotonic()
        try:
            with browser.open(origin + "/api/" + path, timeout=60) as res:
                data = res.read()
                if path == "dashboard":
                    assert json.loads(data)["metrics"]
                elif path.endswith("excel"):
                    assert data.startswith(b"PK")
                else:
                    assert data.startswith(b"%PDF-")
        except HTTPError as err:
            raise RuntimeError((path, err.code)) from None
        print(path, round(1000 * (time.monotonic() - start)), "ms", flush=True)


reports = ["portada", "cedula", "cedulatitular", "oficio", "convenio", "recibo",
           "recibocuotas", "recibocuotas/700001", "reciboanticipo"]
jobs = [[item + "/700001", "dashboard", "dashboard"] for item in reports]
jobs.append(["dashboard/excel"])
sessions = [session() for _ in range(4)]
start = time.monotonic()
with concurrent.futures.ThreadPoolExecutor(4) as pool:
    list(pool.map(check, [(s, sum(jobs[i::4], [])) for i, s in enumerate(sessions)]))
print("elapsed", round(time.monotonic() - start, 2), "s")
