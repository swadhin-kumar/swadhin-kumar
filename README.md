# Circuit Breaker Pattern Demo

A minimal, dependency-free Java implementation of the Circuit Breaker pattern.

## Files

- `CircuitBreaker.java` — the pattern itself (CLOSED / OPEN / HALF_OPEN states)
- `RemoteService.java` — a fake flaky service (fails ~70% of the time)
- `Demo.java` — runs 15 calls through the breaker, one per second, printing state each time

## How to run

### Option A: VS Code (recommended)

1. Open this folder in VS Code (`File > Open Folder...`).
2. Install the **Extension Pack for Java** (Microsoft) if you don't have it — VS Code will prompt you.
3. Open `Demo.java` and click the **Run** button above `main`, or press `F5`.

### Option B: Command line

From inside this folder:

```
javac *.java
java Demo
```

## What to watch for in the output

- First few calls fail (random 70% failure rate) → after 3 failures the breaker trips to **OPEN**.
- While OPEN, calls return "Fallback response" immediately without ever touching `riskyCall()` — that's the "fail fast" behavior.
- After 5 seconds in OPEN, the breaker moves to **HALF_OPEN** and lets the next call through as a trial.
  - If it succeeds → breaker resets to **CLOSED**.
  - If it fails → breaker goes back to **OPEN** for another 5 seconds.

Try tweaking the constructor args in `Demo.java` (`new CircuitBreaker(3, 5000)`) — e.g. lower the threshold to 1, or shorten the timeout — to see the state machine react differently.
