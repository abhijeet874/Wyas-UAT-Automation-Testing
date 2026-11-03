"""Release verdict after `make release-check`.

Reads what the run left in target/ and decides:
  READY       no app bug (script / Appium problems alone do not stop a release)
  CHECK FIRST some failures may be an app bug or a test problem: a person must look before release
  NOT READY   at least one app bug

Inputs (written by make release-check):
  target/first-run.xml      surefire result of the full run (totals)
  target/first-rerun.txt    scenarios that failed in the full run
  target/rerun.txt          scenarios that failed (the same list: release-check does not run failed tests again)
  target/failure-summary.txt  one "TEST FAILED" block per failure (Hooks.collectFailureEvidence)
Outputs:
  target/release-verdict.txt   the verdict and the lists below (also printed)
  target/release-issues.tsv    sheet table: S.No | Build | Module | Issue | Type (paste into Google Sheets)
  target/release-report.html   mail report (open in a browser, Cmd+A, Cmd+C, paste into the mail)
"""
import html
import os
import re
import xml.etree.ElementTree as ET
from collections import OrderedDict
from datetime import date

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
T = os.path.join(ROOT, "target")
FEATURES = os.path.join(ROOT, "src", "test", "resources")

# Failure "Cause" (hooks.Hooks.likelyCause) → issue type in the report
TYPES = [
    ("APP BEHAVIOUR", "Bug"),
    ("TEST SETUP", "Appium failure"),
    ("TEST SERVICE", "Test service failure"),
]
NEEDS_CHECK = "Needs check"  # UI CHANGE / NAVIGATION / OTHER: an app bug or an out-of-date test


def read(name):
    path = os.path.join(T, name)
    return open(path, encoding="utf-8").read() if os.path.exists(path) else ""


def scenario_keys(rerun_text):
    """{(feature path from 'features/', line)} from a rerun file."""
    keys = set()
    for uri, lines in re.findall(r"(\S+?\.feature)((?::\d+)+)", rerun_text):
        rel = uri[uri.index("features/"):] if "features/" in uri else uri
        for line in lines.strip(":").split(":"):
            keys.add((rel, int(line)))
    return keys


def failure_blocks():
    """Last failure block per scenario: {(feature, line): {Scenario, Step, Cause, Error, ...}}."""
    blocks = {}
    for block in re.split(r"\n(?==+ TEST FAILED)", read("failure-summary.txt")):
        info = {}
        for key in ("Scenario", "Feature", "Step", "Cause", "Error", "App/phone", "Time"):
            m = re.search(r"^" + re.escape(key) + r"\s*:\s*(.*)$", block, re.M)
            info[key] = m.group(1).strip() if m else ""
        m = re.match(r"(features/\S+\.feature):(\d+)", info["Feature"])
        if m:
            blocks[(m.group(1), int(m.group(2)))] = info
    return blocks


def feature_info(feature, line):
    """(module tag, scenario tags) from the .feature file."""
    path = os.path.join(FEATURES, feature)
    if not os.path.exists(path):
        return feature.split("/")[1], set()
    lines = open(path, encoding="utf-8").read().splitlines()
    module = next((l.strip().split()[0][1:] for l in lines if l.strip().startswith("@")), feature.split("/")[1])
    tags = set()
    i = line - 2  # tag lines right above the Scenario line
    while 0 <= i < len(lines) and lines[i].strip().startswith("@"):
        tags.update(t[1:] for t in lines[i].split())
        i -= 1
    return module, tags


def issue_type(cause, tags):
    if "known-bug" in tags:
        return "Known bug"
    for prefix, kind in TYPES:
        if cause.startswith(prefix):
            return kind
    return NEEDS_CHECK


def plain(error):
    """Error message in plainer words for the report."""
    e = re.sub(r"\s*expected \[.*?\] but found \[.*?\]\s*$", "", error)
    m = re.search(r"waiting for visibility of element found by (.+?)(, but|$)", e)
    if m:
        e = "An element was not found on the screen: " + m.group(1).replace("AppiumBy.", "").replace("By.", "")
    e = e.replace("…", "").strip()
    return (e[:230] + "…") if len(e) > 230 else e


def build_name(blocks):
    env = read(os.path.join("allure-results", "environment.properties"))
    m = re.search(r"App\.and\.phone=(\S+) (\S+) \(build (\d+)\)", env)
    if not m:
        any_block = next(iter(blocks.values()), {})
        m = re.search(r"(\S+) (\S+) \(build (\d+)\)", any_block.get("App/phone", ""))
    if not m:
        return "unknown build"
    package, version, build = m.groups()
    return ("Oneverse UAT " if package.endswith(".uat") else "Oneverse ") + version + " (build " + build + ")"


def totals():
    try:
        suite = ET.parse(os.path.join(T, "first-run.xml")).getroot()
        return {k: int(suite.get(k, 0)) for k in ("tests", "failures", "errors", "skipped")}
    except (OSError, ET.ParseError):
        return None


def main():
    first = scenario_keys(read("first-rerun.txt"))
    final = scenario_keys(read("rerun.txt")) if os.path.exists(os.path.join(T, "rerun.txt")) else set()
    final &= first or final  # only scenarios of this run
    flaky = first - final
    blocks = failure_blocks()
    build = build_name(blocks)
    tot = totals()

    issues = []  # (module, scenario, issue, type)
    for key in sorted(final):
        info = blocks.get(key, {"Scenario": key[0] + ":" + str(key[1]), "Cause": "", "Error": "no details"})
        module, tags = feature_info(*key)
        issues.append((module, info["Scenario"], plain(info["Error"]), issue_type(info["Cause"], tags)))
    flaky_list = []
    for key in sorted(flaky):
        info = blocks.get(key, {"Scenario": key[0] + ":" + str(key[1])})
        flaky_list.append((feature_info(*key)[0], info["Scenario"]))

    order = ["Bug", NEEDS_CHECK, "Known bug", "Appium failure", "Test service failure"]
    issues.sort(key=lambda i: order.index(i[3]))  # bugs first
    kinds = [i[3] for i in issues]
    if "Bug" in kinds:
        verdict, why = "NOT READY", "the app has a bug (see the Bug rows). Fix it before the release."
    elif NEEDS_CHECK in kinds:
        verdict, why = ("CHECK FIRST", "no clear app bug, but some failures may be an app bug or an out-of-date "
                        "test. Look at the 'Needs check' rows before the release.")
    else:
        verdict, why = "READY", "no app bug found. The build can go live."
        if issues:
            why += " (The failures left are test setup / known bugs, not new app bugs.)"

    total = tot["tests"] if tot else len(first)
    skipped = tot["skipped"] if tot else 0
    passed = max(total - skipped - len(final), 0)

    # ---- text verdict ----
    out = ["", "=" * 70, "RELEASE CHECK: " + verdict, "=" * 70,
           "Build   : " + build,
           "Date    : " + date.today().strftime("%d %b %Y"),
           "Tests   : %d run, %d passed, %d failed, %d skipped" % (total, passed, len(final), skipped),
           "Verdict : " + why, ""]
    if flaky:
        out.insert(-2, "Flaky   : %d failed first but passed when run again (not counted as failures)" % len(flaky))
    counts = OrderedDict()
    for k in kinds:
        counts[k] = counts.get(k, 0) + 1
    if counts:
        out.append("Failures by type: " + ", ".join("%s %d" % kv for kv in counts.items()))
        for kind in ("Bug", NEEDS_CHECK, "Known bug", "Appium failure", "Test service failure"):
            rows = [i for i in issues if i[3] == kind]
            if rows:
                out.append("")
                out.append(kind + ":")
                out += ["  - [%s] %s: %s" % (m, s, e) for m, s, e, _ in rows]
    if flaky_list:
        out.append("")
        out.append("Flaky (passed on the second try):")
        out += ["  - [%s] %s" % f for f in flaky_list]
    out += ["", "Reports: target/release-issues.tsv (sheet), target/release-report.html (mail), make allure-report",
            "=" * 70, ""]
    text = "\n".join(out)
    print(text)
    open(os.path.join(T, "release-verdict.txt"), "w", encoding="utf-8").write(text)

    # ---- sheet table (one row per failed test) ----
    tsv = ["S.No\tBuild\tModule\tIssue\tType"]
    for n, (module, scenario, error, kind) in enumerate(issues, 1):
        tsv.append("\t".join([str(n), build, module, (scenario + ": " + error).replace("\t", " ").lstrip("'\""), kind]))
    if not issues:
        tsv.append("1\t%s\tAll\tAll %d tests passed. No issue found.\tNo issue" % (build, total))
    open(os.path.join(T, "release-issues.tsv"), "w", encoding="utf-8").write("\n".join(tsv) + "\n")

    # ---- mail report (same root cause = one row) ----
    groups = OrderedDict()
    for module, scenario, error, kind in issues:
        key = (kind, re.sub(r"\d+", "#", error)[:90])
        groups.setdefault(key, {"modules": [], "error": error, "kind": kind, "n": 0})
        g = groups[key]
        g["n"] += 1
        if module not in g["modules"]:
            g["modules"].append(module)
    w = "background-color:#ffffff;color:#000000;"
    td = '<td bgcolor="#ffffff" style="%sborder:1px solid #999999;">' % w
    th = '<th bgcolor="#d9e2f3" style="background-color:#d9e2f3;color:#000000;border:1px solid #999999;text-align:left;">'
    table = '<table bgcolor="#ffffff" border="1" cellpadding="6" cellspacing="0" style="%sborder-color:#999999;border-collapse:collapse;font-size:14px">' % w
    colour = {"READY": "#1e7b34", "CHECK FIRST": "#9a6700", "NOT READY": "#b42318"}[verdict]
    rows = "".join("<tr>%s%d</td>%s%s</td>%s%s</td>%s%s</td>%s%d</td></tr>" % (
        td, n, td, html.escape(", ".join(g["modules"])), td, html.escape(g["error"]), td, g["kind"], td, g["n"])
        for n, g in enumerate(groups.values(), 1)) or (
        "<tr>%s1</td>%sAll</td>%sAll tests passed. No issue found.</td>%sNo issue</td>%s0</td></tr>" % ((td,) * 5))
    page = """<html><body bgcolor="#ffffff" style="%sfont-family:Arial,sans-serif;font-size:14px">
<p style="%s">Hi Team,</p>
<p style="%s">Please find the automation test report for the Oneverse Android app.</p>
<p style="%s"><b style="color:%s;">Release check: %s</b> &ndash; %s</p>
%s
<tr>%s<b>Build</b></td>%s%s</td></tr>
<tr>%s<b>Run date</b></td>%s%s</td></tr>
<tr>%s<b>Tests</b></td>%s%d run: %d passed, %d failed, %d skipped</td></tr>
%s
</table>
<p style="%s"><b style="color:#000000;">Issues found</b></p>
%s<tr>%sS.No</th>%sModule</th>%sIssue</th>%sType</th>%sTests affected</th></tr>%s</table>
<p style="%s">Thanks,</p>
</body></html>""" % (w, w, w, w, colour, verdict, html.escape(why), table,
                     td, td, html.escape(build), td, td, date.today().strftime("%d %b %Y"),
                     td, td, total, passed, len(final), skipped,
                     ('<tr>%s<b>Flaky</b></td>%s%d failed first but passed when run again</td></tr>' % (td, td, len(flaky)) if flaky else ''),
                     w, table, th, th, th, th, th, rows, w)
    open(os.path.join(T, "release-report.html"), "w", encoding="utf-8").write(page)


if __name__ == "__main__":
    main()
