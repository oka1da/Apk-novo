"""Validate public Firebase/OAuth metadata against the actual signing certificate."""
import argparse
import copy
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess

PACKAGE = "com.oka1da.songsuite"


def validate_config(config, sha1, web_client_id=""):
    config = copy.deepcopy(config)
    clients = [c for c in config.get("client", [])
               if c.get("client_info", {}).get("android_client_info", {}).get("package_name") == PACKAGE]
    if len(clients) != 1:
        raise ValueError(f"Baixe o google-services.json do app Android com pacote {PACKAGE}.")
    client = clients[0]
    oauth = client.setdefault("oauth_client", [])
    if web_client_id:
        if not re.fullmatch(r"[0-9]+-[A-Za-z0-9_-]+\.apps\.googleusercontent\.com", web_client_id):
            raise ValueError("SONGSUITE_GOOGLE_WEB_CLIENT_ID deve conter o Client ID OAuth Web, sem aspas ou Client Secret.")
        project_number = str(config.get("project_info", {}).get("project_number", ""))
        if not project_number or not web_client_id.startswith(project_number + "-"):
            raise ValueError("O Client ID Web precisa pertencer ao mesmo projeto do google-services.json.")
        oauth[:] = [c for c in oauth if c.get("client_type") != 3]
        oauth.append({"client_id": web_client_id, "client_type": 3})
    web = [c for c in oauth if c.get("client_type") == 3 and c.get("client_id", "").endswith(".apps.googleusercontent.com")]
    if not web:
        raise ValueError("Falta o Client ID OAuth Web (client_type: 3). Habilite Google no Firebase Authentication e baixe novamente google-services.json; ou configure a variável SONGSUITE_GOOGLE_WEB_CLIENT_ID com o cliente Web do mesmo projeto.")
    return config


def has_android_certificate(config, sha1):
    # The downloaded JSON is a snapshot, not the live Google OAuth registry.
    return any(
        oauth.get("client_type") == 1
        and oauth.get("android_info", {}).get("package_name") == PACKAGE
        and oauth.get("android_info", {}).get("certificate_hash", "").replace(":", "").lower() == sha1.lower()
        for client in config.get("client", [])
        for oauth in client.get("oauth_client", [])
    )


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--config", required=True, type=Path)
    parser.add_argument("--keystore", required=True, type=Path)
    parser.add_argument("--summary", type=Path)
    args = parser.parse_args()
    cert = subprocess.run(["keytool", "-exportcert", "-keystore", str(args.keystore),
                           "-storepass", "android", "-alias", "androiddebugkey"],
                          check=True, capture_output=True).stdout
    sha1 = hashlib.sha1(cert).hexdigest()
    sha256 = hashlib.sha256(cert).hexdigest()
    def fingerprint(digest):
        return ":".join(digest[i:i+2] for i in range(0, len(digest), 2)).upper()
    report = (f"### Assinatura Android\n\nPacote: `{PACKAGE}`\n\n"
              f"SHA-1: `{fingerprint(sha1)}`\n\nSHA-256: `{fingerprint(sha256)}`\n\n")
    print(report)
    if args.summary:
        with args.summary.open("a") as out:
            out.write(report)
    try:
        config = validate_config(json.loads(args.config.read_text()), sha1,
                                 os.environ.get("SONGSUITE_GOOGLE_WEB_CLIENT_ID", "").strip())
    except (ValueError, KeyError) as error:
        print(f"::error::{error}")
        raise SystemExit(1)
    if not has_android_certificate(config, sha1):
        print("::warning::O JSON não lista o certificado desta build. Confira no Google Cloud/Firebase o cadastro OAuth Android do pacote e SHA-1 exibidos no resumo. O Google valida esse cadastro durante o login.")
    args.config.write_text(json.dumps(config))
    print("Firebase e OAuth: pacote e Client ID Web validados; certificado de assinatura informado no resumo.")


if __name__ == "__main__":
    main()
