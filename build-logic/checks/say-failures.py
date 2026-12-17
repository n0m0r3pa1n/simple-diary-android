"""Says which tests failed, where GitHub shows it on the page of the check. Reads the results of the tests on the computer and on a phone, of e2e/run.sh, and what Gradle said in check.log."""
import pathlib, re, xml.etree.ElementTree as xml

def say(title, text): print(f"::error title={title}::" + text[:1500].replace("%", "%25").replace("\r", "").replace("\n", "%0A"))

total = 0
for file in [f for where in ("build/outputs/androidTest-results", "build/test-results") for f in pathlib.Path(".").glob(f"**/{where}/**/*.xml")]:
    for case in xml.parse(file).getroot().iter("testcase"):
        total += 1
        for bad in list(case.iter("failure")) + list(case.iter("error")):
            say(f"{case.get('classname', '').split('.')[-1]} {case.get('name')}", bad.text or bad.get("message") or "no words")
for file in pathlib.Path(".").glob("e2e/tests/build/reports/seen/result.txt"):
    for name, words in re.findall(r"(?ms)^\d+\) (\w+\([\w.]+\))\n(.*?)(?=^\d+\) |^FAILURES)", file.read_text()): say("E2E " + name.split("(")[0], words)
log = pathlib.Path("check.log")
if log.exists():
    for words in re.findall(r"(?ms)^\* What went wrong:\n(.*?)(?=^\* Try|^=====|\Z)", log.read_text(errors="replace")): say("Gradle", words)
print(total, "tests looked at")
