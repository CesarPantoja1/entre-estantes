"""Selecciona comprobaciones y valida los commits de un evento de GitHub."""

import json
import os
import re
import subprocess
from pathlib import Path


COMMIT_SUBJECT = re.compile(
    r"(feat|fix|docs|style|refactor|perf|test|build|ci|chore|revert)"
    r"(\([^()\s]+\))?!?: [^\s].*"
)
DOC_FILES = {"README.md", "CONTRIBUTING.md", "CODE_OF_CONDUCT.md", "SECURITY.md", "LICENSE"}
DOC_PREFIXES = ("docs/", ".github/ISSUE_TEMPLATE/")


def git(*args):
    return subprocess.check_output(["git", *args])


def changed_paths(base, head):
    paths = git("diff", "--name-only", "--no-renames", "-z", base, head, "--")
    return [os.fsdecode(path) for path in paths.split(b"\0") if path]


def components_for(paths):
    components = set()
    for path in paths:
        if path.startswith("frontend/"):
            components.add("frontend")
        elif path.startswith("backend/"):
            components.add("backend")
        elif (
            path not in DOC_FILES
            and not path.startswith(DOC_PREFIXES)
            and path != ".github/pull_request_template.md"
        ):
            return {"backend", "frontend"}
    return components


def commits_in_range(base, head):
    fields = git("log", "--no-merges", "-z", "--format=%H%x00%s", f"{base}..{head}").split(b"\0")
    fields.pop()
    return [
        (sha.decode("ascii"), subject.decode("utf-8", errors="replace"))
        for sha, subject in zip(fields[::2], fields[1::2], strict=True)
    ]


def analyze(event_name, event):
    if event_name == "workflow_dispatch":
        return {"frontend", "backend"}, None, [], "Ejecución manual"

    if event.get("deleted"):
        return set(), None, [], "Eliminación de rama"

    if event_name == "pull_request":
        request = event["pull_request"]
        head = request["head"]["sha"]
        base = git("merge-base", request["base"]["sha"], head).decode("ascii").strip()
        reason = "Cambios del pull request"
    else:
        head = event["after"]
        base = event["before"]
        has_base = base.strip("0") and subprocess.run(
            ["git", "cat-file", "-e", f"{base}^{{commit}}"], capture_output=True, check=False
        ).returncode == 0
        if not has_base:
            # Al crear la rama o faltar la base, el evento conserva los commits del push.
            commits = []
            for item in event.get("commits", []):
                if len(git("show", "-s", "--format=%P", item["id"]).split()) < 2:
                    subject = next(iter(item["message"].splitlines()), "")
                    commits.append((item["id"], subject))
            return {"frontend", "backend"}, None, commits, "Push sin base disponible"
        reason = "Cambios del push"

    paths = changed_paths(base, head)
    return components_for(paths), len(paths), commits_in_range(base, head), reason


def main():
    event = json.loads(Path(os.environ["GITHUB_EVENT_PATH"]).read_text(encoding="utf-8"))
    components, path_count, commits, reason = analyze(os.environ["GITHUB_EVENT_NAME"], event)
    invalid = [(sha, subject) for sha, subject in commits if not COMMIT_SUBJECT.fullmatch(subject)]
    outputs = {
        "backend": str("backend" in components).lower(),
        "frontend": str("frontend" in components).lower(),
        "archivos": str(path_count) if path_count is not None else "No aplica",
        "commits": len(commits),
        "invalidos": len(invalid),
        "motivo": reason,
    }
    with Path(os.environ["GITHUB_OUTPUT"]).open("a", encoding="utf-8") as stream:
        for key, value in outputs.items():
            stream.write(f"{key}={value}\n")
    for sha, subject in invalid:
        print(f"::error title=Conventional Commits::El commit {sha[:12]} requiere el formato tipo(alcance): descripción.")
        print(f"  {sha[:12]} {subject!r}")


if __name__ == "__main__":
    main()
