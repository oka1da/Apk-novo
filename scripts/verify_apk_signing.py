"""Check the APK's verified signer, not just the restored keystore file."""
import argparse
import hashlib
import os
from pathlib import Path
import re
import subprocess
import ssl

parser = argparse.ArgumentParser()
parser.add_argument("--apk", required=True)
parser.add_argument("--keystore", required=True)
parser.add_argument("--apksigner")
parser.add_argument("--sign", action="store_true", help="Sign with the configured keystore before verification")
args = parser.parse_args()
if not args.apksigner:
    tools = sorted((Path(os.environ["ANDROID_HOME"]) / "build-tools").glob("*/apksigner"),
                   key=lambda p: [int(n) for n in re.findall(r"\d+", p.parent.name)])
    if not tools:
        raise SystemExit("apksigner não encontrado no Android SDK.")
    args.apksigner = str(tools[-1])
cert = subprocess.run(["keytool", "-exportcert", "-keystore", args.keystore,
                       "-storepass", "android", "-alias", "androiddebugkey"],
                      check=True, capture_output=True).stdout
expected = hashlib.sha1(cert).hexdigest()
apk = Path(args.apk)
candidate = apk
if args.sign:
    candidate = apk.with_name(apk.stem + "-signed.apk")
    subprocess.run([args.apksigner, "sign", "--ks", args.keystore,
                    "--ks-key-alias", "androiddebugkey", "--ks-pass", "pass:android",
                    "--key-pass", "pass:android", "--out", str(candidate), str(apk)], check=True)
output = subprocess.run([args.apksigner, "verify", "--print-certs-pem", str(candidate)],
                        check=True, capture_output=True, text=True).stdout
certificates = re.findall(r"-----BEGIN CERTIFICATE-----[\s\S]+?-----END CERTIFICATE-----", output)
signers = [hashlib.sha1(ssl.PEM_cert_to_DER_cert(cert)).hexdigest() for cert in certificates]
if signers != [expected]:
    print("SHA-1 esperado: " + expected)
    print("SHA-1 encontrados: " + ", ".join(signers))
    raise SystemExit("O APK foi assinado com outro certificado. Artefato não será publicado.")
if args.sign:
    candidate.replace(apk)
print("Assinatura do APK validada. SHA-1: " + ":".join(expected[i:i+2] for i in range(0, len(expected), 2)).upper())
