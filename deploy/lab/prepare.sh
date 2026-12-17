#!/bin/sh
set -eu
cd "$(dirname "$0")/../.."
umask 077
lab=target/lab8/private
mkdir -p "$lab"
for key in DB_PASSWORD MYSQL_ROOT_PASSWORD GOOGLE_CLIENT_SECRET; do
    if [ ! -s "$lab/$key" ]; then openssl rand -hex 32 > "$lab/$key"; fi
done
if [ ! -s "$lab/local.crt" ] || ! openssl x509 -checkend 3600 -noout -in "$lab/local.crt" >/dev/null; then
    openssl req -x509 -newkey rsa:2048 -nodes -days 3 -subj '/CN=localhost' \
      -addext 'subjectAltName=DNS:localhost,IP:127.0.0.1' -keyout "$lab/local.key" -out "$lab/local.crt" 2>/dev/null
fi
# Compose mounts files as-is. Only disposable synthetic values, in a private parent directory.
chmod 700 "$lab"
chmod 444 "$lab/DB_PASSWORD" "$lab/GOOGLE_CLIENT_SECRET" "$lab/MYSQL_ROOT_PASSWORD"
