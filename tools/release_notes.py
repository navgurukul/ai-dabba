"""Check and print the Play "What's new" text for a release (used by .github/workflows/play-internal.yml).

  python -I tools/release_notes.py <last-released-commit> > notes.txt

Whoever pushes to main (a person or a coding agent) writes the notes in store/release-notes.txt in the same push:
what changed since the last release, in words a parent understands. Raw commit text is never published.

- Notes file updated since the last release and passes the check  -> those notes are published.
- App code changed but the notes file was not updated              -> the job fails: write the notes and push again.
- Nothing a learner could see changed (only tooling, docs, tests)  -> released with no notes.
The check rejects notes over 500 characters or with anything internal or technical (tools, commits, AI, Claude, code).
"""
import re
import subprocess
import sys

NOTES_FILE = "store/release-notes.txt"
APP_PATHS = ["app/src/main", "core/src/main"]  # changes here can be seen by parents
MAX = 500
BANNED = re.compile(
    r"claude|anthropic|openai|gpt|\bai\b|co-?authored|commit|github|workflow|pipeline|\bci\b|gradle|kotlin|compose|"
    r"refactor|\bbump|version ?code|internal test|service account|\bapi\b|\bsdk\b|unit test|\btests?\b|\bbuild\b|"
    r"\bcsv\b|\.kt\b|\.py\b|lorem|as an ai|release notes", re.I)


def git(*args, input_text=None):
    return subprocess.run(["git", *args], capture_output=True, text=True, encoding="utf-8", errors="replace",
                          check=True, input=input_text).stdout


def main():
    base = sys.argv[1] if len(sys.argv) > 1 else ""
    try:
        git("cat-file", "-e", f"{base}^{{commit}}")
    except subprocess.CalledProcessError:
        try:
            base = git("rev-parse", "HEAD~1").strip()
        except subprocess.CalledProcessError:
            # The first commit: compare with the empty tree, so everything counts as new.
            base = git("hash-object", "-t", "tree", "--stdin", input_text="").strip()
    notes_changed = bool(git("diff", "--name-only", f"{base}..HEAD", "--", NOTES_FILE).strip())
    app_changed = bool(git("diff", "--name-only", f"{base}..HEAD", "--", *APP_PATHS).strip())
    with open(NOTES_FILE, encoding="utf-8") as f:
        text = "\n".join(l for l in f.read().splitlines() if not l.lstrip().startswith("#")).strip()

    if not notes_changed or not text:
        if app_changed:
            sys.exit(f"::error::The app changed since the last release ({base[:7]}), but {NOTES_FILE} was not updated. "
                     "Write what changed for parents in that file (see its header) and push again.")
        print("::notice::No changes a parent would notice; releasing without notes.", file=sys.stderr)
        return
    if len(text) > MAX:
        sys.exit(f"::error::{NOTES_FILE} has {len(text)} characters; Play allows {MAX}.")
    bad = BANNED.search(text)
    if bad:
        sys.exit(f"::error::{NOTES_FILE} mentions \"{bad.group(0)}\". Write for parents only: no tools, code, "
                 "commits or AI.")
    print(text)
    print(f"Release notes:\n{text}", file=sys.stderr)


if __name__ == "__main__":
    main()
