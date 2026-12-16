"""Run integration tests on a private, disposable MySQL 8.4.5 distribution."""
import argparse
import os
from pathlib import Path
import secrets
import socket
import subprocess
import tempfile
import time

project = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument("mysql_home", type=Path, help="Extracted official MySQL 8.4.5 archive")
parser.add_argument("--maven", default=str(project / ("mvnw.cmd" if os.name == "nt" else "mvnw")))
args = parser.parse_args()
home = args.mysql_home.resolve(strict=True)
suffix = ".exe" if os.name == "nt" else ""
server = [home / "bin" / ("mysqld" + suffix), "--no-defaults"]
version = subprocess.check_output(server + ["--version"], text=True)
if "Ver 8.4.5 " not in version:
    raise SystemExit("Expected MySQL 8.4.5")

with tempfile.TemporaryDirectory(prefix="juzgado-mysql-") as folder:
    work = Path(folder).resolve()
    if work.parent != Path(tempfile.gettempdir()).resolve():
        raise SystemExit("Unexpected temporary directory")
    with socket.socket() as probe:
        probe.bind(("127.0.0.1", 0))
        port = probe.getsockname()[1]
    secret = secrets.token_hex(32)
    setup = work / "init.sql"
    ddl = (project / "src/test/resources/mysql84-fixture.sql").read_text(encoding="utf-8")
    ddl += "\n" + (project / "sql/V005__google_identity.sql").read_text(encoding="utf-8")
    ddl += "\n" + (project / "sql/V007__dashboard_dates.sql").read_text(encoding="utf-8")
    # --init-file has no authenticated user. Set the definer only in this disposable instance.
    ddl = ddl.replace("CREATE TRIGGER", "CREATE DEFINER='root'@'localhost' TRIGGER")
    statements = " ".join(line.strip() for line in ddl.splitlines() if not line.startswith("--"))
    schema = "USE juzgado_test;\n" + statements.replace(";", ";\n")
    setup.write_text(
        f"ALTER USER 'root'@'localhost' IDENTIFIED BY '{secrets.token_hex(32)}';\n"
        "CREATE DATABASE juzgado_test CHARACTER SET utf8mb4;\n"
        f"{schema}"
        f"CREATE USER 'fixture'@'127.0.0.1' IDENTIFIED BY '{secret}';\n"
        "GRANT SELECT,INSERT,UPDATE,DELETE ON juzgado_test.* TO 'fixture'@'127.0.0.1';\n"
        "GRANT SHUTDOWN ON *.* TO 'fixture'@'127.0.0.1';\n", encoding="ascii")
    server += [f"--basedir={home}", f"--datadir={work / 'data'}", f"--log-error={work / 'mysql.log'}",
               "--mysqlx=OFF", "--secure-file-priv=NULL", "--skip-log-bin"]
    subprocess.run(server + ["--initialize-insecure"], check=True, cwd=work)
    options = [f"--port={port}", "--bind-address=127.0.0.1", "--skip-name-resolve",
               f"--init-file={setup}", "--default-time-zone=+00:00"]
    if os.name != "nt":
        options.append(f"--socket={work / 'mysql.sock'}")
    process = subprocess.Popen(server + options, cwd=work)
    client = ["--no-defaults", "--protocol=TCP", "--host=127.0.0.1", f"--port={port}", "--user=fixture"]
    client_env = dict(os.environ, MYSQL_PWD=secret)
    try:
        for _ in range(120):
            if process.poll() is not None:
                raise SystemExit("Disposable MySQL failed to start")
            result = subprocess.run([home / "bin" / ("mysql" + suffix), *client,
                                     "-Nse", "SELECT VERSION()", "juzgado_test"],
                                    env=client_env, capture_output=True, text=True)
            if result.returncode == 0 and result.stdout.strip() == "8.4.5":
                break
            time.sleep(.5)
        else:
            raise SystemExit("Temporary MySQL did not become ready")
        setup.unlink()
        env = {k: v for k, v in os.environ.items() if not k.upper().startswith(
            ("DB_", "SPRING_", "GOOGLE_", "SESSION_", "PUBLIC_URL", "MYSQL_", "JUZGADO_TEST_"))}
        env.update(JUZGADO_TEST_PORT=str(port), JUZGADO_TEST_PASSWORD=secret)
        subprocess.run([args.maven, "-B", "-ntp", "verify"], cwd=project, env=env, check=True)
    finally:
        if process.poll() is None:
            subprocess.run([home / "bin" / ("mysqladmin" + suffix), *client, "shutdown"],
                           env=client_env, capture_output=True)
            try:
                process.wait(timeout=20)
            except subprocess.TimeoutExpired:
                process.terminate()
                process.wait(timeout=20)
