#!/usr/bin/env python3
"""Is this version slower than an earlier one?  python3 tools/compare.py <earlier commit> [pairs, 16 as delivered]

Method: docs/BENCHMARK.md. Needs Linux, git and a tree that builds (libs/ filled)."""
import os, pathlib, random, re, shutil, statistics as st, subprocess, sys, time

LIMIT = 1.05
# Java compiles in the foreground and collects garbage in one way, or each run would be a little different program.
QUIET = dict(os.environ, JAVA_TOOL_OPTIONS="-Xbatch -XX:+UseSerialGC -XX:-UseAdaptiveSizePolicy", _JAVA_OPTIONS="")
here = pathlib.Path(__file__).resolve().parent.parent
ref = sys.argv[1]; most = int(sys.argv[2]) if len(sys.argv) > 2 else 16
old = here.parent / (here.name + "-reference")
T = "src/servertest/java/com/kuroneko87/bannerhost/servertest/"

def sh(*a, **k): return subprocess.run(a, check=True, **k)

if old.exists(): sh("git", "-C", str(here), "worktree", "remove", "--force", str(old))
sh("git", "-C", str(here), "worktree", "add", "-q", "--detach", str(old), ref)
if not (old / "libs").exists(): (old / "libs").symlink_to(here / "libs")
# The same measuring code in both.
shutil.copy(here / T / "Compare.java", old / T / "Compare.java")
main = old / T / "ServerTests.java"; s = main.read_text()
if 'case "compare"' not in s: main.write_text(s.replace('            case "bench" ->', '            case "compare" -> Compare.add(script);\n            case "bench" ->', 1))
assets = "build/moddev/minecraft_assets.properties"
(old / assets).parent.mkdir(parents=True, exist_ok=True); shutil.copy(here / assets, old / assets)
run = "run-servertest"
for d in (old, here):
    (d / run).mkdir(exist_ok=True)
    for f in ("eula.txt", "server.properties"):
        if not (d / run / f).exists(): shutil.copy(here / run / f, d / run / f)
    sh("gradle", "servertestClasses", "exampleClasses" if (d / "src/example").exists() else "classes", "-x", "downloadAssets", "-q", cwd=d, stderr=subprocess.DEVNULL)  # nothing is compiled between the runs

def measure(d):
    shutil.rmtree(d / run / "world", ignore_errors=True)
    while os.getloadavg()[0] > 0.7: time.sleep(5)  # not before the computer is quiet
    out = subprocess.run(["gradle", "runServer", "-x", "downloadAssets", "-PserverTest=compare", "--console=plain"], cwd=d, capture_output=True, text=True, env=QUIET).stdout
    rows = re.findall(r"\[COMPARE\] (.+?)\|\d+\|([\d.]+)\|([\d.]+)\|([\d.]+)\|(\d+)", out)
    if len(rows) != 24: sys.exit(f"{d}: only {len(rows)} of 24 blocks\n" + out[-2000:])
    r = {}
    for scene, tick, cmd, yard, mem in rows: r.setdefault(scene, []).append((float(tick) / float(yard), float(cmd) / float(yard), int(mem)))
    # The median of the blocks of one run. A disturbed block does not count.
    return {k: tuple(st.median(x[i] for x in v) for i in range(3)) for k, v in r.items()}

def interval(ratios):
    rnd = random.Random(1); m = sorted(st.mean(rnd.choices(ratios, k=len(ratios))) for _ in range(5000))
    return st.mean(ratios), m[125], m[4874]

pairs = []
for i in range(most):
    order = (old, here) if i % 4 in (0, 3) else (here, old)
    got = {d: measure(d) for d in order}
    pairs.append((got[old], got[here]))
    total = [st.geometric_mean(b[k][0] / a[k][0] for k in a) for a, b in pairs]
    mid, low, high = interval(total)
    print(f"pair {i + 1}: whole tick {total[-1]:.3f}, so far {mid:.3f} [{low:.3f}, {high:.3f}]", flush=True)
    if i >= 3 and (high <= LIMIT or low > LIMIT): break
print("\n| Scene | Whole tick | Command side | Memory |\n|---|---|---|---|")
for k in pairs[0][0]:
    f = lambda j: "{:.3f} [{:.3f}, {:.3f}]".format(*interval([b[k][j] / a[k][j] for a, b in pairs]))
    print(f"| {k} | {f(0)} | {f(1)} | {f(2)} |")
print(f"\n{'PASSED' if high <= LIMIT else 'FAILED' if low > LIMIT else 'UNDECIDED'}: {mid:.3f} times the time of {ref}, with 95% certainty between {low:.3f} and {high:.3f}. Limit {LIMIT}")
sh("git", "-C", str(here), "worktree", "remove", "--force", str(old))
