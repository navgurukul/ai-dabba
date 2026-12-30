"""Checks on the release build (run by CI after building; also fine to run locally).

  python -I tools/check_release.py

- The release app asks for no permissions except those listed in store/allowed-permissions.txt (none by default).
- No ads, analytics, Firebase, Play services or in-app review libraries are in the build (Play Families policy).
- The bundle is at most 25 MB, although it holds two native engines for two kinds of phone.
- Both engines are in the APK for both kinds of phone, and load on phones with 16 KB memory pages (Play asks for it).
- No model or voice is inside the app: each has its own licence and is downloaded only when the person asks.
"""
import glob, os, re, struct, subprocess, sys, zipfile
from pathlib import Path

sys.stdout.reconfigure(encoding="utf-8")
ROOT = Path(__file__).resolve().parent.parent
BLOCKED = re.compile(r"firebase|play-services|com\.google\.android\.gms|com\.google\.android\.play|admob|"
                     r"facebook|appsflyer|adjust|mixpanel|amplitude|segment|crashlytics|sentry|onesignal", re.I)
MAX_MB = 25


def fail(msg):
    print(f"::error::{msg}")
    sys.exit(1)


def page_size(so):
    """The smallest alignment of the parts of a 64-bit library that are loaded into memory."""
    start, = struct.unpack_from("<Q", so, 32)
    count, = struct.unpack_from("<H", so, 56)
    parts = [start + i * 56 for i in range(count)]
    return min(struct.unpack_from("<Q", so, p + 48)[0] for p in parts if struct.unpack_from("<I", so, p)[0] == 1)


def aapt2():
    home = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if not home:
        lp = ROOT / "local.properties"
        if lp.exists():
            m = re.search(r"sdk\.dir=(.*)", lp.read_text())
            home = m and m.group(1).replace("\\:", ":").replace("\\\\", "\\")
    tools = sorted(glob.glob(os.path.join(home or "", "build-tools", "*", "aapt2*")))
    return tools[-1] if tools else None


def main():
    apk = ROOT / "app/build/outputs/apk/release/app-release.apk"
    if not apk.exists():
        unsigned = ROOT / "app/build/outputs/apk/release/app-release-unsigned.apk"
        apk = unsigned if unsigned.exists() else apk
    if not apk.exists():
        fail("No release APK: run ./gradlew assembleRelease first.")
    tool = aapt2()
    if not tool:
        fail("aapt2 not found (Android SDK build-tools).")
    out = subprocess.run([tool, "dump", "permissions", str(apk)], capture_output=True, text=True, check=True).stdout
    perms = [l.split("name='")[1].split("'")[0] for l in out.splitlines() if "uses-permission" in l and "name='" in l]
    # Android adds this one to every app built for API 33+; it can't be used outside the app itself.
    perms = [p for p in perms if not p.endswith(".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")]
    listed = (ROOT / "store/allowed-permissions.txt").read_text(encoding="utf-8").splitlines()
    allowed = {l.strip() for l in listed if l.strip() and not l.startswith("#")}
    extra = [p for p in perms if p not in allowed]
    if extra:
        fail("The release app asks for permissions it isn't meant to: " + ", ".join(extra) + ". Remove them in "
             "app/src/main/AndroidManifest.xml (tools:node=\"remove\"), or, if the app truly needs one, list it in "
             "store/allowed-permissions.txt and explain it in the privacy policy.")
    print("permissions: " + (", ".join(perms) or "none"))

    gradlew = "gradlew.bat" if os.name == "nt" else "./gradlew"
    r = subprocess.run([str(ROOT / gradlew) if os.name == "nt" else gradlew, "-q", ":app:dependencies",
                        "--configuration", "releaseRuntimeClasspath"], cwd=ROOT, capture_output=True, text=True)
    deps = r.stdout
    # An empty or failed listing would let anything through: fail instead of passing unchecked.
    if r.returncode != 0 or "androidx.compose" not in deps:
        fail("Could not list the release libraries (gradlew :app:dependencies failed), so they were not checked.\n"
             + r.stderr[-1500:])
    bad = sorted({m.group(0) for m in BLOCKED.finditer(deps)})
    if bad:
        fail("Blocked libraries in the release build: " + ", ".join(bad) + " (ads, tracking and Play services are "
             "not allowed in this app).")
    print("libraries: no ads, tracking or Play services")

    with zipfile.ZipFile(apk) as z:
        names = z.namelist()
        for abi in ("arm64-v8a", "armeabi-v7a"):
            for lib in ("libsherpa-onnx-jni.so", "libtinyasr_jni.so"):
                name = f"lib/{abi}/{lib}"
                if name not in names:
                    fail(f"{name} is not in the app: run tools/build_native.sh before the build.")
                if abi == "arm64-v8a" and page_size(z.read(name)) < 16384:
                    fail(f"{name} does not load on phones with 16 KB pages.")
        models = [n for n in names if n.endswith((".onnx", ".tzf", ".gguf")) or "espeak-ng-data" in n]
        if models:
            fail("A model is inside the app: " + ", ".join(models[:5]))
    print("engines: both, for arm64-v8a (16 KB pages) and armeabi-v7a; no model inside the app")

    aab = ROOT / "app/build/outputs/bundle/release/app-release.aab"
    if not aab.exists():
        fail("No release bundle: run ./gradlew bundleRelease first, so its size can be checked.")
    mb = aab.stat().st_size / 1e6
    if mb > MAX_MB:
        fail(f"The bundle is {mb:.1f} MB; the limit is {MAX_MB} MB.")
    print(f"bundle: {mb:.1f} MB")


if __name__ == "__main__":
    main()
