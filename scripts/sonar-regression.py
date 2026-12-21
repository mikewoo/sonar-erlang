#!/usr/bin/env python3
# SonarQube Erlang Plugin
# Copyright © 2026 MingMing Gui <ahqsgmm@gmail.com>
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU Lesser General Public License as published by
# the Free Software Foundation, either version 3 of the License, or
# (at your option) any later version.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU Lesser General Public License for more details.
#
# You should have received a copy of the GNU Lesser General Public License
# along with this program.  If not, see <http://www.gnu.org/licenses/>.
"""Regression comparison for sonar-erlang analysis results.

Reads per-rule counts of open issues and security hotspots, plus a few
measures, for projects that are already analysed on a SonarQube server, and
compares two such snapshots: for example the same projects analysed with two
plugin versions, or on two server versions.

Commands:
  snapshot        read the counts from a server and write a JSON snapshot
  compare         compare two snapshots (exit status 0: same, 1: different)
  ensure-profile  create or update an Erlang quality profile with every
                  non-template, non-deprecated rule active and assign it to
                  projects, so that different servers analyse with the same rules

Examples:
  scripts/sonar-regression.py ensure-profile --url http://localhost:19099 \\
      --token-file ~/.sonar-token --name 'Erlang All Rules (verify)' \\
      --project sonar-erlang-verify-xref --project sonar-erlang-verify-elvis
  scripts/sonar-regression.py snapshot --url http://localhost:19000 \\
      --token-file ~/.sonar-token --profile 'Erlang All Rules (verify)' \\
      --project sonar-erlang-verify-xref --project sonar-erlang-verify-elvis \\
      --label '1.7.1 on 26.9' -o /tmp/snap-171-26.9.json
  scripts/sonar-regression.py compare /tmp/snap-171-26.9.json /tmp/snap-180-26.9.json

Only open issues are counted, so issues closed by earlier analyses do not
count: issueStatuses OPEN,CONFIRMED on SonarQube 10.4 and later, statuses
OPEN,CONFIRMED,REOPENED on older servers (10.4 deprecated the statuses
parameter; both select the same issues). Hotspots are counted whatever their
review status. Only the Python standard library is used. The token is read
from --token-file or the SONAR_TOKEN environment variable and is never
printed. HTTP proxy settings from the environment are ignored. Errors exit
with status 2.
"""
import argparse
import base64
import datetime
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request

LANGUAGE = "erlang"
# Filters for open issues. Servers that do not know issueStatuses ignore it
# silently and would count closed issues too, so pick by server version.
ISSUE_FILTER = {"issueStatuses": "OPEN,CONFIRMED"}
LEGACY_ISSUE_FILTER = {"statuses": "OPEN,CONFIRMED,REOPENED"}
ISSUE_FILTER_SINCE = (10, 4)
DEFAULT_METRICS = "files,ncloc,functions,complexity,comment_lines"
SNAPSHOT_FORMAT = 1
# api/issues/search and api/hotspots/search stop paging at 10,000 results.
MAX_RESULTS = 10000


class SonarError(Exception):
    pass


class Sonar:
    """Minimal client for the SonarQube Web API (9.9 LTS and later)."""

    def __init__(self, url, token):
        self.url = url.rstrip("/")
        auth = base64.b64encode((token + ":").encode("utf-8")).decode("ascii")
        self.headers = {"Authorization": "Basic " + auth}
        self.opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
        self._version = None
        self._rule_keys = None

    def version(self):
        if self._version is None:
            self._version = self.text("/api/server/version")
        return self._version

    def issue_filter(self):
        """The open-issue filter this server understands."""
        if version_tuple(self.version()) >= ISSUE_FILTER_SINCE:
            return dict(ISSUE_FILTER)
        return dict(LEGACY_ISSUE_FILTER)

    def rule_keys(self):
        """Keys of all Erlang rules, external ones included; read once."""
        if self._rule_keys is None:
            rules = paged(self, "/api/rules/search", "rules",
                          languages=LANGUAGE, include_external="true", f="repo")
            self._rule_keys = [rule["key"] for rule in rules]
        return self._rule_keys

    def _call(self, method, path, params):
        query = urllib.parse.urlencode(params)
        url = self.url + path
        data = None
        if method == "GET":
            if query:
                url += "?" + query
        else:
            data = query.encode("utf-8")
        request = urllib.request.Request(url, data=data, method=method, headers=self.headers)
        if data is not None:
            request.add_header("Content-Type", "application/x-www-form-urlencoded")
        try:
            with self.opener.open(request, timeout=120) as response:
                return response.read().decode("utf-8")
        except urllib.error.HTTPError as e:
            detail = e.read().decode("utf-8", "replace")[:300]
            raise SonarError(f"{method} {path}: HTTP {e.code} {detail}") from None
        except urllib.error.URLError as e:
            raise SonarError(f"{method} {path}: {e.reason}") from None

    def get(self, path, **params):
        body = self._call("GET", path, params)
        try:
            return json.loads(body)
        except ValueError:
            raise SonarError(f"GET {path}: not JSON: {body[:200]!r}") from None

    def text(self, path):
        return self._call("GET", path, {}).strip()

    def post(self, path, **params):
        body = self._call("POST", path, params)
        try:
            return json.loads(body) if body.strip() else {}
        except ValueError:
            raise SonarError(f"POST {path}: not JSON: {body[:200]!r}") from None


def read_token(path):
    if path:
        with open(os.path.expanduser(path), encoding="utf-8") as f:
            token = f.read().strip()
    else:
        token = os.environ.get("SONAR_TOKEN", "").strip()
    if not token:
        raise SonarError("no token: pass --token-file or set SONAR_TOKEN")
    return token


def paged(sonar, path, items_key, **params):
    """Yields every item of a paged search; fails past the 10,000 result cap."""
    page = 1
    seen = 0
    while True:
        data = sonar.get(path, p=page, ps=500, **params)
        items = data.get(items_key, [])
        yield from items
        seen += len(items)
        total = data.get("paging", {}).get("total", data.get("total", seen))
        if seen >= total or not items:
            return
        if seen >= MAX_RESULTS:
            raise SonarError(f"{path}: more than {MAX_RESULTS} results ({total})")
        page += 1


def issue_total(data):
    return data.get("paging", {}).get("total", data.get("total", 0))


def version_tuple(version):
    """(major, minor) of a server version such as '9.9.6.92038' or '26.9.0.1234'."""
    parts = []
    for part in str(version).split(".")[:2]:
        digits = "".join(c for c in part if c.isdigit())
        if not digits:
            break
        parts.append(int(digits))
    if not parts:
        raise SonarError(f"cannot read the server version {version!r}")
    return tuple(parts + [0] * (2 - len(parts)))


def count_issues(sonar, project):
    query = {"projects": project, **sonar.issue_filter()}
    data = sonar.get("/api/issues/search", ps=1, facets="rules", **query)
    total = issue_total(data)
    counts = {}
    for facet in data.get("facets", []):
        if facet.get("property") == "rules":
            counts = {v["val"]: v["count"] for v in facet.get("values", []) if v.get("count")}
    if sum(counts.values()) != total:
        # The rules facet lists a limited number of rules: count rule by rule.
        counts = {}
        for rule in sonar.rule_keys():
            n = issue_total(sonar.get("/api/issues/search", ps=1, rules=rule, **query))
            if n:
                counts[rule] = n
        if sum(counts.values()) != total:
            raise SonarError(f"{project}: per-rule issue counts add up to "
                             f"{sum(counts.values())}, expected {total}")
    return {"total": total, "rules": dict(sorted(counts.items()))}


def count_hotspots(sonar, project):
    counts = {}
    for hotspot in paged(sonar, "/api/hotspots/search", "hotspots", projectKey=project):
        rule = hotspot.get("ruleKey", "?")
        counts[rule] = counts.get(rule, 0) + 1
    return {"total": sum(counts.values()), "rules": dict(sorted(counts.items()))}


def number(value):
    try:
        f = float(value)
    except (TypeError, ValueError):
        return value
    return int(f) if f.is_integer() else f


def read_measures(sonar, project, metrics):
    data = sonar.get("/api/measures/component", component=project, metricKeys=metrics)
    found = sorted(data.get("component", {}).get("measures", []), key=lambda m: m["metric"])
    return {m["metric"]: number(m.get("value")) for m in found}


def project_profile(sonar, project):
    profiles = sonar.get("/api/qualityprofiles/search", project=project,
                         language=LANGUAGE).get("profiles", [])
    if not profiles:
        return None
    p = profiles[0]
    return {"name": p.get("name"), "activeRules": p.get("activeRuleCount"),
            "builtIn": p.get("isBuiltIn")}


def plugin_version(sonar):
    try:
        plugins = sonar.get("/api/plugins/installed").get("plugins", [])
    except SonarError:
        return None  # may need the Administer System permission
    return next((p.get("version") for p in plugins if p.get("key") == LANGUAGE), None)


def snapshot(args):
    sonar = Sonar(args.url, read_token(args.token_file))
    now = datetime.datetime.now(datetime.timezone.utc)
    result = {
        "format": SNAPSHOT_FORMAT,
        "label": args.label,
        "takenAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "server": {"url": args.url, "version": sonar.version(),
                   "issueFilter": sonar.issue_filter()},
        "plugin": plugin_version(sonar),
        "projects": {},
    }
    for project in args.project:
        profile = project_profile(sonar, project)
        name = (profile or {}).get("name")
        if args.profile and name != args.profile:
            raise SonarError(f"{project}: quality profile is {name!r}, expected {args.profile!r}")
        entry = {
            "profile": profile,
            "issues": count_issues(sonar, project),
            "hotspots": count_hotspots(sonar, project),
            "measures": read_measures(sonar, project, args.metrics),
        }
        result["projects"][project] = entry
        print(f"{project}: {entry['issues']['total']} issues, "
              f"{entry['hotspots']['total']} hotspots", file=sys.stderr)
    text = json.dumps(result, indent=2, ensure_ascii=False) + "\n"
    if args.output == "-":
        sys.stdout.write(text)
    else:
        with open(args.output, "w", encoding="utf-8") as f:
            f.write(text)
        print(f"wrote {args.output}", file=sys.stderr)
    return 0


def load_snapshot(path):
    try:
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
    except (OSError, ValueError) as e:
        raise SonarError(f"{path}: {e}") from None
    if not isinstance(data, dict):
        raise SonarError(f"{path}: not a snapshot (expected a JSON object)")
    if data.get("format") != SNAPSHOT_FORMAT:
        raise SonarError(f"{path}: unknown snapshot format {data.get('format')!r}")
    check_snapshot(path, data)
    return data


def check_snapshot(path, data):
    """Fails with SonarError unless the snapshot has the shape compare() reads."""
    projects = data.get("projects")
    if not isinstance(projects, dict):
        raise SonarError(f"{path}: 'projects' must be an object")
    for project, entry in projects.items():
        where = f"{path}: project {project!r}"
        if not isinstance(entry, dict):
            raise SonarError(f"{where}: must be an object")
        for section in ("issues", "hotspots"):
            counts = entry.get(section)
            if not isinstance(counts, dict):
                raise SonarError(f"{where}: '{section}' must be an object")
            if not isinstance(counts.get("total"), int):
                raise SonarError(f"{where}: '{section}.total' must be an integer")
            rules = counts.get("rules")
            if not isinstance(rules, dict) or not all(
                    isinstance(n, int) for n in rules.values()):
                raise SonarError(f"{where}: '{section}.rules' must map rule keys to integers")
        for section in ("measures", "profile"):
            if entry.get(section) is not None and not isinstance(entry[section], dict):
                raise SonarError(f"{where}: '{section}' must be an object")
    for section in ("server",):
        if data.get(section) is not None and not isinstance(data[section], dict):
            raise SonarError(f"{path}: '{section}' must be an object")


def describe(snap):
    server = snap.get("server") or {}
    parts = [snap.get("label") or "(no label)", "server " + str(server.get("version"))]
    if snap.get("plugin"):
        parts.append("plugin " + str(snap["plugin"]))
    parts.append(str(snap.get("takenAt")))
    return ", ".join(parts)


def diff_rows(a, b, missing, show_all):
    """Rows (key, value in A, value in B); only differing keys unless show_all."""
    rows = []
    for key in sorted(set(a) | set(b)):
        va, vb = a.get(key, missing), b.get(key, missing)
        if show_all or va != vb:
            rows.append((key, va, vb))
    return rows


def show(value):
    return "-" if value is None else str(value)


def delta(va, vb):
    if va == vb:
        return ""
    if isinstance(va, (int, float)) and isinstance(vb, (int, float)):
        d = vb - va
        return f"{d:+d}" if isinstance(d, int) else f"{d:+.3f}"
    return "changed"


def print_rows(title, rows):
    if not rows:
        return
    width = max(len(title), max(len(row[0]) for row in rows))
    print(f"  {title:<{width}}  {'A':>8}  {'B':>8}")
    for key, va, vb in rows:
        print(f"  {key:<{width}}  {show(va):>8}  {show(vb):>8}  {delta(va, vb)}")


def compare(args):
    a, b = load_snapshot(args.a), load_snapshot(args.b)
    print("A: " + describe(a))
    print("B: " + describe(b))
    different = False
    for project in sorted(set(a["projects"]) | set(b["projects"])):
        pa, pb = a["projects"].get(project), b["projects"].get(project)
        print()
        print(project)
        if pa is None or pb is None:
            print("  only in " + ("B" if pa is None else "A"))
            different = True
            continue
        qa, qb = pa.get("profile") or {}, pb.get("profile") or {}
        if (qa.get("name"), qa.get("activeRules")) != (qb.get("name"), qb.get("activeRules")):
            print(f"  note: quality profiles differ: A {qa.get('name')!r} "
                  f"({qa.get('activeRules')} rules), B {qb.get('name')!r} "
                  f"({qb.get('activeRules')} rules)")
        same = True
        for section, missing in (("issues", 0), ("hotspots", 0), ("measures", None)):
            if section == "measures":
                va, vb = pa.get(section, {}), pb.get(section, {})
            else:
                va = dict(pa[section]["rules"], **{"(total)": pa[section]["total"]})
                vb = dict(pb[section]["rules"], **{"(total)": pb[section]["total"]})
            if diff_rows(va, vb, missing, False):
                same = False
            print_rows(section, diff_rows(va, vb, missing, args.all))
        if same:
            print("  same")
        different = different or not same
    print()
    print("result: " + ("different" if different else "same"))
    return 1 if different else 0


def find_profile(sonar, name):
    profiles = sonar.get("/api/qualityprofiles/search", language=LANGUAGE).get("profiles", [])
    return next((p for p in profiles if p.get("name") == name), None)


def ensure_profile(args):
    sonar = Sonar(args.url, read_token(args.token_file))
    profile = find_profile(sonar, args.name)
    if profile is None:
        created = sonar.post("/api/qualityprofiles/create", name=args.name, language=LANGUAGE)
        key = (created.get("profile") or {}).get("key")
        if not key:
            raise SonarError(f"creating profile {args.name!r}: no key in the response")
        print(f"created profile {args.name!r}", file=sys.stderr)
    elif profile.get("isBuiltIn"):
        raise SonarError(f"{args.name!r} is a built-in profile and cannot be changed")
    else:
        key = profile["key"]
    wanted = {"languages": LANGUAGE, "is_template": "false", "statuses": "READY,BETA"}
    result = sonar.post("/api/qualityprofiles/activate_rules", targetKey=key,
                        qprofile=key, activation="false", **wanted)
    print(f"activated {result.get('succeeded', 0)} rules", file=sys.stderr)
    if result.get("failed"):
        raise SonarError(f"{result['failed']} rules could not be activated")
    expected = issue_total(sonar.get("/api/rules/search", ps=1, **wanted))
    active = issue_total(sonar.get("/api/rules/search", ps=1, qprofile=key, activation="true"))
    if active != expected:
        raise SonarError(f"{args.name!r} has {active} active rules, expected {expected}")
    print(f"profile {args.name!r}: {active} active rules", file=sys.stderr)
    for project in args.project:
        sonar.post("/api/qualityprofiles/add_project", language=LANGUAGE,
                   qualityProfile=args.name, project=project)
        print(f"{project}: uses {args.name!r}; analyse it again before taking a snapshot",
              file=sys.stderr)
    return 0


def add_server_arguments(parser):
    parser.add_argument("--url", required=True, help="SonarQube server URL")
    parser.add_argument("--token-file",
                        help="file holding a user token (default: $SONAR_TOKEN)")
    parser.add_argument("--project", action="append", required=True, metavar="KEY",
                        help="project key; repeat for several projects")


def parse_args(argv):
    parser = argparse.ArgumentParser(
        description=__doc__.split("\n\n", 1)[0],
        epilog=__doc__.split("\n\n", 1)[1],
        formatter_class=argparse.RawDescriptionHelpFormatter)
    commands = parser.add_subparsers(dest="command", required=True)

    p = commands.add_parser("snapshot", help="write a JSON snapshot of per-rule counts")
    add_server_arguments(p)
    p.add_argument("--label", default="", help="free text stored in the snapshot")
    p.add_argument("--profile",
                   help="fail unless every project uses this Erlang quality profile")
    p.add_argument("--metrics", default=DEFAULT_METRICS,
                   help=f"comma-separated metric keys (default: {DEFAULT_METRICS})")
    p.add_argument("-o", "--output", default="-", help="output file (default: stdout)")
    p.set_defaults(func=snapshot)

    p = commands.add_parser("compare", help="compare two snapshots")
    p.add_argument("a", help="snapshot A (the baseline)")
    p.add_argument("b", help="snapshot B")
    p.add_argument("--all", action="store_true", help="list equal rows too")
    p.set_defaults(func=compare)

    p = commands.add_parser("ensure-profile",
                            help="create or update a profile with all Erlang rules active")
    add_server_arguments(p)
    p.add_argument("--name", required=True, help="quality profile name")
    p.set_defaults(func=ensure_profile)
    return parser.parse_args(argv)


def main(argv=None):
    args = parse_args(argv)
    try:
        return args.func(args)
    except SonarError as e:
        print(f"error: {e}", file=sys.stderr)
        return 2
    except OSError as e:
        print(f"error: {e}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())