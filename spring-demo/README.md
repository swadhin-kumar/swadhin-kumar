# Resilience4j @CircuitBreaker demo

Same flaky-service scenario as the plain-Java demo one level up
([../CircuitBreaker.java](../CircuitBreaker.java), [../Demo.java](../Demo.java),
[../RemoteService.java](../RemoteService.java)), but the breaker itself is no
longer hand-written - it's provided by Resilience4j and activated with an
annotation.

## Files

| File | Role |
|---|---|
| [pom.xml](pom.xml) | Maven build: Spring Boot + `resilience4j-spring-boot3` + `spring-boot-starter-aop` |
| [BreakerDemoApplication.java](src/main/java/com/example/breakerdemo/BreakerDemoApplication.java) | `main()` entry point |
| [RemoteService.java](src/main/java/com/example/breakerdemo/RemoteService.java) | The flaky call, guarded by `@CircuitBreaker` |
| [DemoRunner.java](src/main/java/com/example/breakerdemo/DemoRunner.java) | Drives 15 calls, 1s apart, like the original `Demo.java` |
| [application.yml](src/main/resources/application.yml) | Breaker config (thresholds, timeout) - equivalent of the constructor args `new CircuitBreaker(3, 5000)` |

## How to run

In IntelliJ: open `spring-demo/` as a Maven project (or add it as a module to
this workspace), let it resolve dependencies, then run/debug
`BreakerDemoApplication.main()`.

From the command line, if you have Maven + a JDK on PATH:

```
cd spring-demo
mvn spring-boot:run
```

## The key difference from the plain-Java version

In [../CircuitBreaker.java](../CircuitBreaker.java), `Demo.java` explicitly calls:

```java
breaker.call(service::riskyCall, () -> "Fallback response");
```

Here, `DemoRunner` just calls the method directly:

```java
remoteService.riskyCall();
```

No breaker object is passed around. Instead, because `riskyCall()` is
annotated `@CircuitBreaker(name = "remoteService", fallbackMethod = "fallback")`,
Spring never hands you the real `RemoteService` bean - it hands you a
**proxy** that wraps it. Every call to `riskyCall()` actually goes:

```
caller -> proxy -> [ask Resilience4j: is "remoteService" breaker CLOSED/OPEN/HALF_OPEN?]
                       -> CLOSED/HALF_OPEN: run real riskyCall(), record success/failure
                       -> OPEN: skip riskyCall() entirely
                    -> on failure or OPEN: call fallback(Exception) instead
                 -> real riskyCall() OR fallback() result returned to caller
```

That's structurally identical to the `if (state == OPEN) ... try { operation.get() } catch { onFailure() }`
logic in `CircuitBreaker.java` - it's just moved from code you wrote into
library code that reacts to the annotation + `application.yml` config.

## Where to put breakpoints to see the flow

1. **`RemoteService.riskyCall()`**, the `if (Math.random() < 0.7)` line -
   confirms whether the *real* method body ran this iteration. While the
   breaker is OPEN, this breakpoint should stop firing entirely - calls get
   short-circuited by the proxy before reaching here.
2. **`RemoteService.fallback()`** - fires on every failure AND on every
   call blocked while OPEN. Inspect `e.getClass()`: you'll see
   `RuntimeException` (real failure) vs `CallNotPermittedException`
   (breaker was OPEN, call was blocked).
3. **The lambdas in `DemoRunner.run()`** (`onStateTransition`,
   `onCallNotPermitted`, `onError`, `onSuccess`) - these fire from inside
   Resilience4j's internal state machine itself. Watching these alongside
   #1/#2 shows you the state machine reacting to each call in real time.

## Expected console shape

Because `riskyCall()` fails ~70% of the time and the window/threshold are
set to "3 calls, 100% failure rate", you'll typically see something like:

```
>>> CALL FAILED: Service unavailable
Call 0 -> Fallback response (cause: RuntimeException: Service unavailable) (state=CLOSED)
>>> CALL FAILED: Service unavailable
Call 1 -> Fallback response (cause: RuntimeException: Service unavailable) (state=CLOSED)
>>> CALL FAILED: Service unavailable
>>> STATE TRANSITION: CLOSED_TO_OPEN
Call 2 -> Fallback response (cause: RuntimeException: Service unavailable) (state=OPEN)
>>> CALL BLOCKED (breaker OPEN) - fallback runs, riskyCall() body does NOT execute
Call 3 -> Fallback response (cause: CallNotPermittedException: ...) (state=OPEN)
... (blocked calls for ~5s) ...
>>> STATE TRANSITION: OPEN_TO_HALF_OPEN
>>> CALL SUCCEEDED   (or CALL FAILED again)
>>> STATE TRANSITION: HALF_OPEN_TO_CLOSED   (or HALF_OPEN_TO_OPEN)
```

Exact call numbers vary since failures are random, but the shape - a few
real failures, a `CLOSED_TO_OPEN` transition, several blocked calls, then an
`OPEN_TO_HALF_OPEN` probe - will match the plain-Java demo's behavior.
