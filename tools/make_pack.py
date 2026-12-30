"""Make a model pack: one zip the app can download, check and unpack.

  python -I tools/make_pack.py <out.zip> <name in pack>=<file or folder> ...

A source ending in .gz is unpacked first. The same input gives the same zip, so the SHA-256 in catalogue.json can be
checked again. Every pack needs a LICENSE.txt.
"""
import gzip, hashlib, sys, zipfile
from pathlib import Path


def main():
    out, pairs = Path(sys.argv[1]), [a.split("=", 1) for a in sys.argv[2:]]
    files = {}
    for name, src in pairs:
        p = Path(src)
        if p.is_dir():
            for f in sorted(p.rglob("*")):
                if f.is_file():
                    files[f"{name}/{f.relative_to(p).as_posix()}"] = f.read_bytes()
        else:
            files[name] = gzip.decompress(p.read_bytes()) if p.suffix == ".gz" else p.read_bytes()
    if "LICENSE.txt" not in files:
        sys.exit("A pack needs LICENSE.txt")
    if b"\r" in files.get("tokens.txt", b""):
        sys.exit("tokens.txt has Windows line endings: the speaking engine would end the app")
    out.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for name in sorted(files):
            info = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            z.writestr(info, files[name])
    data = out.read_bytes()
    print(f'{out.name}\n  "bytes": {len(data)}, "unpacked": {sum(map(len, files.values()))},\n'
          f'  "sha256": "{hashlib.sha256(data).hexdigest()}"')


if __name__ == "__main__":
    main()
