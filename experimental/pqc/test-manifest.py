#!/usr/bin/env python3
"""Independent policy, public-vector and ephemeral-key tests; no production keys."""
from pathlib import Path
import base64, hashlib, json, os, subprocess, tempfile, urllib.request

root = Path(__file__).resolve().parents[2]
src = Path(__file__).resolve().parent
bc = root / ".local/pqc-probe/bcprov-jdk18on-1.87.jar"
base = "https://raw.githubusercontent.com/usnistgov/ACVP-Server/master/gen-val/json-files/ML-DSA-sigVer-FIPS204/"
def checked(data, digest):
    if hashlib.sha256(data).hexdigest() != digest:
        raise ValueError("Unexpected SHA-256; review source before using")
    return data
def load(name, digest):
    with urllib.request.urlopen(base+name, timeout=30) as f:
        data = f.read(25000001)
    if len(data) > 25000000:
        raise ValueError("Vector file too large")
    return json.loads(checked(data, digest))
checked(bc.read_bytes(), "12d2d3dd82a9ec15e92ec7c7943ee64f6097c6dc12c07e984f1693b77565b9aa")
a = load("prompt.json", "c079f98addbde09bb8a577fa37683fa592a32e82ea116f1de21c91eda8c8c9bb")
b = load("expectedResults.json", "09404115e6ae01df4d7da39d26923f5e7d0f4f4aa8337968e06151ec322e4013")
g = next(g for g in a["testGroups"] if g["tgId"] == 5)
assert (g["parameterSet"], g["signatureInterface"], g["preHash"]) == ("ML-DSA-87", "external", "pure")
expected = {t["tcId"]: t["testPassed"] for gg in b["testGroups"] if gg["tgId"] == 5 for t in gg["tests"]}
assert len(g["tests"]) == len(expected) == 15
assert {t["tcId"] for t in g["tests"]} == set(expected)
def enc(x):
    return base64.b64encode(bytes.fromhex(x)).decode("ascii")
with tempfile.TemporaryDirectory(prefix="ptm-manifest-tests-") as directory:
    out = Path(directory)
    vector = out / "nist.tsv"
    vector.write_text("".join("\t".join([str(t["tcId"]), *[enc(t[k]) for k in ("pk","message","context","signature")], str(expected[t["tcId"]]).lower()])+"\n" for t in g["tests"]), encoding="ascii")
    subprocess.run(["javac", "--release", "8", "-d", str(out), str(src/"UpdateManifestV2.java"), str(src/"UpdateManifestV2Test.java")], check=True)
    subprocess.run(["java", "-cp", str(out), "pro.cybernetic.projectortemperaturemonitor.UpdateManifestV2Test"], check=True)
    subprocess.run(["javac", "--release", "8", "-cp", str(bc), "-d", str(out), str(src/"MlDsaVectorTest.java")], check=True)
    subprocess.run(["java", "-cp", str(out)+":"+str(bc), "pro.cybernetic.projectortemperaturemonitor.MlDsaVectorTest", str(vector)], check=True)

    subprocess.run(["javac", "--release", "8", "-cp", str(bc)+":"+str(out), "-d", str(out), str(src/"PinnedManifestVerifier.java"), str(src/"PinnedManifestVerifierTest.java")], check=True)
    subprocess.run(["java", "-cp", str(out)+":"+str(bc), "pro.cybernetic.projectortemperaturemonitor.PinnedManifestVerifierTest"], check=True)

    android_jar = Path(os.environ.get("ANDROID_HOME", str(Path.home()/"android-sdk"))) / "platforms/android-35/android.jar"
    if not android_jar.is_file():
        raise FileNotFoundError("Android API 35 android.jar required for host adapter test")
    cp = str(out)+":"+str(bc)+":"+str(android_jar)
    subprocess.run(["javac", "--release", "8", "-cp", cp, "-d", str(out), *[str(src/n) for n in ("VerifiedUpdateGate.java","VerifiedUpdateGateTest.java","UpdateStateCodec.java","PreferenceUpdateStateStore.java","UpdateStateCodecTest.java")]], check=True)
    subprocess.run(["java", "-cp", cp, "pro.cybernetic.projectortemperaturemonitor.VerifiedUpdateGateTest"], check=True)
    subprocess.run(["java", "-cp", cp, "pro.cybernetic.projectortemperaturemonitor.UpdateStateCodecTest"], check=True)
