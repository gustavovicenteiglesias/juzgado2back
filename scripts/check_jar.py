"""Verify the Spring Boot package after mvnw clean verify, without printing secrets."""
import os
import re
from pathlib import Path
from zipfile import ZipFile


def check(condition, message):
    if not condition:
        raise SystemExit(message)


target = Path(__file__).resolve().parents[1] / "target"
jars = list(target.glob("*.jar"))
check(len(jars) == 1, "Expected one application JAR")
settings = {
    "spring.datasource.url": "DB_URL",
    "spring.datasource.username": "DB_USERNAME",
    "spring.datasource.password": "DB_PASSWORD",
    "app.google.client-id": "GOOGLE_CLIENT_ID",
    "app.google.client-secret": "GOOGLE_CLIENT_SECRET",
    "app.public-url": "PUBLIC_URL",
}
markers = [os.environ[key].encode() for key in [*settings.values(), "RDS_STORE_PASSWORD"] if os.environ.get(key)]
with ZipFile(jars[0]) as jar:
    prefix = "BOOT-INF/classes/"
    props = jar.read(prefix + "application.properties").decode().splitlines()
    for name, env in settings.items():
        values = [line.partition("=")[2].strip() for line in props
                  if line.partition("=")[0].strip() == name]
        check(values == ["${" + env + "}"], "Expected external configuration for " + name)
    check(prefix + "reports/logo.png" in jar.namelist(), "Missing logo")
    for name in jar.namelist():
        if name.endswith("/"):
            continue
        check("jjwt-" not in name and "/security/jwt/" not in name, "Legacy authentication packaged")
        check(not name.endswith(".jasper"), "Legacy serialized report in JAR")
        check(not re.search(r"(?i)(^|/)(\.env[^/]*|[^/]*\.(p12|pem|key|jks|pfx|keystore|log))$", name),
              "Private file in application package")
        check(not re.search(r"(?i)/[^/]*log4j[^/]*\.jar$", name), "Log4j in runtime dependencies")
        if name.startswith(prefix):
            data = jar.read(name)
            check(not re.search(rb"(?i)-----BEGIN [^-\n]*PRIVATE KEY-----|jdbc:mysql:|server\.ssl\.key-store-password", data),
                  "Unexpected embedded credentials or database URL")
            check(not any(marker in data for marker in markers), "External value found in application resources")
print("JAR passed configuration, private material and Log4j checks")
