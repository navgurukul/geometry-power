"""Builds and tests topics in turn, first come first served, two requests to a Gradle run. Called by tools/topic.sh.

Many builders share one laptop. Each call leaves a request in build/queue; whoever is first takes the build lock (the same
one tools/app.sh uses), runs its own request together with the next one, and leaves the other its result.
"""
import json, os, re, shutil, subprocess, sys, time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
Q, LOCK = ROOT / "build/queue", ROOT / "build/one-at-a-time"
WHO = ROOT / "build/building-now"
AT_ONCE = 2
LONGEST = 25 * 60  # seconds for one Gradle run; the tests themselves stop after 8 minutes a topic
ME = os.getpid()


def alive(pid):
    try:
        os.kill(int(pid), 0)
        return True
    except (OSError, ValueError):
        return False


def target(topic, what):
    return f":topics:{topic}:" + ("compileDebugUnitTestKotlin" if what == "compile" else "testDebugUnitTest")


def lock():
    try:
        LOCK.mkdir()
    except FileExistsError:
        try:
            old = (LOCK / "pid").read_text().strip()
        except OSError:
            return False
        if old and not alive(old):
            shutil.rmtree(LOCK, ignore_errors=True)
        return False
    (LOCK / "pid").write_text(str(ME))
    return True


def waiting():
    out = []
    for f in sorted(Q.glob("*.ask")):
        try:
            r = json.loads(f.read_text())
        except (OSError, ValueError):
            continue
        if alive(r["pid"]):
            out.append((f, r))
        else:
            f.unlink(missing_ok=True)
    return out


def run(asks):
    args = ["./gradlew", "--console=plain", "--continue"]
    for r in asks:
        args.append(target(r["topic"], r["what"]))
        if r["what"] not in ("", "compile"):
            args += ["--tests", r["what"]]
        if r["what"] == "":
            shutil.rmtree(ROOT / "topics" / r["topic"] / "build/shots", ignore_errors=True)  # old pictures look like new ones
    WHO.write_text(" and ".join(r["topic"] for r in asks))
    try:
        out = subprocess.run(args, cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, errors="replace", timeout=LONGEST).stdout
    except subprocess.TimeoutExpired as e:  # nobody else should wait for a build that has stuck
        out = (e.stdout or b"").decode(errors="replace") if isinstance(e.stdout, bytes) else (e.stdout or "")
        out += f"\nerror: stopped after {LONGEST // 60} minutes without an end\n"
    parts = re.split(r"(?m)^(?=> Task |FAILURE: |\* What went wrong)", out)
    for r in asks:
        t, goal = r["topic"], target(r["topic"], r["what"])
        others = [f":topics:{o['topic']}:" for o in asks if o is not r]
        mine = [x for x in parts if not any(x.startswith("> Task " + o) or (x.startswith("* What") and o in x) for o in others)]
        log = "".join(mine)
        slow = "exceeded its configured timeout" in log and goal in log
        ok = re.search(r"(?m)^> Task " + re.escape(goal) + r"( (?!FAILED)|$)", log) is not None and not re.search(r"(?m)^> Task " + re.escape(goal) + " FAILED", log)
        if ok:  # another topic in the same run may have failed; its bad news is not this one's
            log = "".join(x for x in mine if not x.startswith(("FAILURE: ", "* What went wrong")))
        (ROOT / f"build/topic-{t}.log").write_text(log + f"\n{'PASSED' if ok else 'FAILED'} {t} {r['what'] or 'all tests'}\n")
        # Gradle prints the plain header above a failing test's own output too, so the header alone proves nothing.
        keep = re.compile(r"^e: |FAILED|error:|AssertionError|Exception|Caused by|^\s+at org\.navgurukul|tests completed|No tests found|SAY |STUCK ")
        seen, lines = set(), []
        for l in log.splitlines():
            if keep.search(l) and not l.startswith("w:") and l not in seen:
                seen.add(l); lines.append(l)
        name = r["what"] or "all tests"
        lines = lines[:60] + (["TIMED OUT: the tests were stopped after their time limit, so what is missing above was never run. Is the laptop overloaded? Run again, or fewer tests at a time."] if slow else []) + [f"PASSED {t} {name}" if ok else f"FAILED {t} (full log: build/topic-{t}.log)"]
        tmp = Q / f"{r['id']}.tmp"
        tmp.write_text(json.dumps({"ok": ok, "text": "\n".join(lines)}))
        tmp.rename(Q / f"{r['id']}.done")


def main():
    topic, what = sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else ""
    if not (ROOT / "topics" / topic / "build.gradle.kts").exists():
        sys.exit(f"No topics/{topic}/build.gradle.kts yet")
    Q.mkdir(parents=True, exist_ok=True)
    me = {"id": f"{time.time_ns()}-{ME}", "pid": ME, "topic": topic, "what": what}
    ask, taken, done = (Q / f"{me['id']}.{x}" for x in ("ask", "taken", "done"))
    ask.write_text(json.dumps(me))
    start, told = time.time(), 0
    try:
        while True:
            if done.exists():
                res = json.loads(done.read_text())
                print(res["text"])
                sys.exit(0 if res["ok"] else 1)
            if taken.exists():
                if not alive(taken.read_text()) and not done.exists():  # whoever was building for us stopped: ask again
                    taken.unlink(); ask.write_text(json.dumps(me))
            else:
                line = waiting()
                if line and line[0][1]["id"] == me["id"] and lock():
                    try:
                        asks = [me]
                        for f, r in waiting():
                            if len(asks) < AT_ONCE and r["topic"] not in [a["topic"] for a in asks]:
                                (Q / f"{r['id']}.taken").write_text(str(ME)); f.unlink(missing_ok=True); asks.append(r)
                        ask.unlink(missing_ok=True)
                        run(asks)
                    finally:
                        shutil.rmtree(LOCK, ignore_errors=True)
                    continue
                if time.time() - start > told + 60:
                    told += 60
                    try:
                        who = WHO.read_text()
                    except OSError:
                        who = "the app or nobody"
                    print(f"waiting {told}s, {[r['id'] for _, r in line].index(me['id']) if ask.exists() else 0} ahead, building now: {who}", flush=True)
            time.sleep(1)
    finally:
        for f in (ask, taken, done):
            f.unlink(missing_ok=True)


main()
