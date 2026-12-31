# Comparing the speed of two versions

`python3 tools/compare.py <earlier commit>` answers one question: does a tick take more than 5% longer than before? It is run before a branch is merged and before a release, not after every change.

## Why the simple way failed

On 2026-12-30 five runs of each version gave 3.9% by the average and 5.5% by the median, while runs of one and the same version differed by up to 14%. Average ticks of single long runs show the computer's mood as much as the code.

## What is different

| Source of error | Answer |
|---|---|
| The computer is faster at one time than at another | Before and after each block it does a fixed piece of work. Times count in units of that, not in milliseconds |
| Drift over an hour | Versions run in pairs, in the order A B, B A, B A, A B. Only the two of a pair are compared |
| Something else is running | No run starts before the load is low, nothing is compiled in between, and processor time of the server thread is measured, not the clock |
| Single slow ticks, garbage collection | Median of 120 ticks for each block, median of six blocks for each run |
| Code that is not compiled yet | 400 ticks before the first block |
| The change is small beside Minecraft's own work | The command side, which is Bannerhost's part at the end of a tick, is measured by itself as well |
| Reading too much into a number | A 95% interval over the pairs, by drawing them again 5000 times |

## The decision

- **Passed**: the whole interval is at or below 1.05.
- **Failed**: the whole interval is above 1.05.
- **Undecided**: 1.05 lies inside. After the last pair that is the result, and it is written down as such. More pairs are allowed, choosing among runs is not.

It stops after four pairs if the matter is clear. A pair takes about 8 minutes.

## How exact it is

Tried on 2026-12-31 by comparing a version with itself, where the right answer is 1.00:

| | Pair 1 | Pair 2 |
|---|---|---|
| Ordinary Java settings | 0.958 | 1.086 |
| Compiling in the foreground, simple garbage collector | 1.076 | 0.959 |

So on that computer, a rented one with two processor cores, a single pair is wrong by up to 9%, and the Java settings did not change that. Two pairs prove nothing. **About 16 pairs, two hours, are needed there to tell 5% apart**, which is why that is the number as delivered. On a computer of one's own with more cores fewer may do. Whoever wants to know compares a version with itself first.

Scenes: 100 and 200 soldiers in formation, standing and marching. 500 and more are not part of the decision, see API-I7.

The numbers in milliseconds that players care about are in [BETA.md](BETA.md). They come from other test modes and are good to a tenth or so.
