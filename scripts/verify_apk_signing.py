"""Check the APK's verified signer, not just the restored keystore file."""
import argparse
import hashlib
import re
import subprocess

parser = argparse.ArgumentParser()
parser.add_argument("--apk", required=True)
parser.add_argument("--keystore", required=True)
parser.add_argument("--apksigner", required=True)
args = parser.parse_args()
cert = subprocess.run(["keytool", "-exportcert", "-keystore", args.keystore,
                       "-storepass", "android", "-alias", "androiddebugkey"],
                      check=True, capture_output=True).stdout
expected = hashlib.sha1(cert).hexdigest()
output = subprocess.run([args.apksigner, "verify", "--print-certs", args.apk],
                        check=True, capture_output=True, text=True).stdout
signers = re.findall(r"Signer #\d+ certificate SHA-1 digest: ([a-fA-F0-9]+)", output)
if [s.lower() for s in signers] != [expected]:
    raise SystemExit("O APK foi assinado com outro certificado. Artefato não será publicado.")
print("Assinatura do APK validada. SHA-1: " + ":".join(expected[i:i+2] for i in range(0, len(expected), 2)).upper())
