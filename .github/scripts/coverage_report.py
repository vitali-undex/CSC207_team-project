"""Writes line coverage per layer (and per use case) to the GitHub Actions run summary.

Usage: python3 coverage_report.py target/site/jacoco/jacoco.csv
"""
import collections
import csv
import os
import sys


def main(path):
    if not os.path.exists(path):
        print("No coverage report at " + path)
        return
    totals = collections.OrderedDict()
    with open(path, newline="") as report:
        for row in csv.DictReader(report):
            package = row["PACKAGE"]
            key = package if package.startswith("use_case.") else package.split(".")[0]
            missed, covered = totals.get(key, (0, 0))
            totals[key] = (missed + int(row["LINE_MISSED"]), covered + int(row["LINE_COVERED"]))
    lines = ["## Line coverage", "", "| Layer | Lines covered | Coverage |", "| --- | --- | --- |"]
    for key in sorted(totals):
        missed, covered = totals[key]
        total = missed + covered
        percent = 100.0 * covered / total if total else 100.0
        lines.append("| `%s` | %d of %d | %.1f%% |" % (key, covered, total, percent))
    text = "\n".join(lines) + "\n"
    print(text)
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a") as out:
            out.write(text)


if __name__ == "__main__":
    main(sys.argv[1])
