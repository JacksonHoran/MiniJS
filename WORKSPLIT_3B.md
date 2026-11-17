# Project 3b Work Split

Project 3b adds evaluation to the MiniJS REPL from project 3a. The work is split evenly by grading points: 3.5 of 7 each. Phase 1 must be finished and pushed before Phase 2 starts, because conditionals, loops, and the REPL all depend on the value type, the store, and the evaluator's signature.

Project 3a must be finished first. Phase 2 of this split builds on the 3a REPL.

| Grading item | Points | Owner |
|---|---:|---|
| Variable | 1 | Jackson |
| Assignment | 1 | Jackson |
| Block | 1 | Jackson |
| Testing: variable, assignment, block | 0.5 | Jackson |
| Conditional | 0.5 | Victor |
| Loop | 0.5 | Victor |
| Integration with REPL | 1 | Victor |
| Testing: conditional, loop, REPL, failures | 1.5 | Victor |
| **Total** | **7** | **3.5 each** |

## Completion status

The implementation is complete on `victor-implementation`; merging it into `main`
and submitting on Sakai remain. The README documents running the REPL, blank-line
submission, semantics, and an example session. The repository is private;
course staff access still needs confirmation before submission.

| Assignment requirement | Implementation | Verification |
|---|---|---|
| Integer values and mutable memory | `values.scala` | `TestEvaluator` |
| Variables, assignment, block | `behaviors.scala` | `TestEvaluator`, `Test` |
| Conditional and loop | `behaviors.scala` | `TestEvaluator`, `Test` |
| REPL integration, memory before/after, top-level `Try` | `Calculator.scala` | `TestCalculator` |
| Valid examples and runtime failures | Evaluator and REPL | 161 passing tests; live `sbt run` checked |

## Shared design

Both phases follow these rules so the pieces fit together.

### Values
- Add `enum Value derives CanEqual: case Num(value: Int)` in a new file, `src/main/scala/values.scala`. `Num` is the only kind of value for now.

### Store
- The store maps variable names to values: `type Store = collection.mutable.Map[String, Value]`.
- The map itself is mutable, so assigning to a new name defines it. This differs from the `misc-scala` imperative example, which uses an immutable map of mutable cells and needs every variable declared in advance.
- The store lives as long as the REPL session, so variables carry over from one input to the next.

### Evaluator (`src/main/scala/behaviors.scala`)
- Change `evaluate` to `evaluate(store: Store)(e: Expr): Value`. It assumes success and throws on failure.
- Wrap only the top-level call in `Try`, in the REPL and in tests. A failure must not end the REPL.
- Follow the structural operational semantics on the course site: <http://lucproglangcourse.github.io/representationinterpretation.html#structured-operational-semantics-sos>.

### What each construct evaluates to

| Construct | Result |
|---|---|
| Expression | Its value |
| Variable | Its value in the store, or throws `NoSuchFieldException(name)` if it is not defined |
| Assignment | `Num(0)`, which stands for void |
| Block | The value of its last statement, or `Num(0)` if it is empty |
| Conditional | The value of the branch that runs. A nonzero guard means true |
| Loop | `Num(0)`, which stands for void. A nonzero guard means keep looping |

### Failures
- An undefined variable fails with `NoSuchFieldException`, as in the assignment's example output.
- Division or modulus by zero fails with `ArithmeticException`. Real JavaScript gives `Infinity` or `NaN` here, but our only values are `Int`s.
- When a statement fails, earlier statements in the same input keep their effects. After `x = 1; z;`, the store still holds `x -> Num(1)`. JavaScript behaves the same way.

### Matching JavaScript
The assignment says our interpreter should behave like a real JavaScript console. `jsconsole0.png` in the repo root is the screenshot the assignment provides. It shows Chrome's console running the loop example and then reading `r`:

![Chrome JavaScript console running the loop example](jsconsole0.png)

```
> x = 2; y = 3; r = 0; while (y) { r = r + x ; y = y - 1; }
< 0
> r;
< 6
```

Our REPL should print `Success(Num(0))` for the first line and `Success(Num(6))` for `r;`. Use this pair as a test.

Chrome prints `0` for the first line because a loop's result is the value of the last statement that ran, `y = y - 1`. Our loops always return `Num(0)`, so the results agree here only by chance. Chrome also prints `3` for `x = 3;`, but the assignment says assignment returns void. Where the assignment's rules and Chrome disagree, follow the assignment.

## Phase 1: Jackson

### Values and store
- Add `Value` and `Store` as described under Shared design.

### Evaluator (`src/main/scala/behaviors.scala`)
- Change `evaluate` to take the store, and make the arithmetic cases return `Num`.
- **Variable:** look the name up in the store. Throw `NoSuchFieldException(name)` if it is missing.
- **Assignment:** evaluate the right side, store the result under the name, and return `Num(0)`. Assigning to a new name defines it.
- **Block:** evaluate the statements in order and return the last value, or `Num(0)` if the block is empty.
- Leave `Cond` and `Loop` throwing `UnsupportedOperationException` for Victor.
- Update `src/main/scala/Calculator.scala` or the REPL just enough to compile with the new signature. Victor does the real REPL work.

### Tests (`src/test/scala/`)
- Add a `TestEvaluator.scala` that starts each test with an empty store.
- Test that expression fixtures evaluate to the same numbers as before.
- Test that `x = 5;` returns `Num(0)` and leaves `x -> Num(5)` in the store.
- Test that `{ x = 7; x; }` returns `Num(7)`.
- Test that `x = 5 ; y = 7;` defines both variables.
- Test that `z;` and `x = y + 1;` fail with `NoSuchFieldException` when `y` is undefined.
- Test that `x = 1; z;` fails but leaves `x -> Num(1)` in the store.

### Done when
- [x] `sbt test` passes.
- [x] The work is pushed to `main`.
- [x] Phase 2 builds on the merged Phase 1 implementation.

## Phase 2: Victor

Start from the pushed Phase 1 code. Reuse the fixtures in `TestFixtures.scala` and the helpers in `TestEvaluator.scala` rather than writing new ones.

### Evaluator (`src/main/scala/behaviors.scala`)
- **Conditional:** evaluate the guard. If it is nonzero, evaluate and return the then-branch. Otherwise evaluate and return the else-branch. A missing `else` is already an empty `Block()`, so it returns `Num(0)`.
- **Loop:** evaluate the guard. While it is nonzero, run the body and check the guard again. Return `Num(0)`.

### REPL
- Create one empty store when the REPL starts and keep it for the whole session.
- For each input, print the lines in this order:

  ```
  Memory: Map()
  minijs> x = 3;
  You entered: x = 3;
  The parsed statements are: ...
  The unparsed statements are: ...
  It evaluates to Success(Num(0))
  Memory: Map(x -> Num(3))
  ```

- Print the store before the prompt and again after evaluating.
- Wrap evaluation in `Try`, so a failure prints `It evaluates to Failure(...)` and the REPL keeps running.
- Keep the JSON output from project 3a.
- Update `README.md` with an example session.

### Tests (`src/test/scala/`)
- Test that `if (1) { x = 2; } else { x = 3; }` sets `x` to 2, and that a guard of `0` sets it to 3.
- Test that a conditional returns the value of the branch that runs, such as `if (1) { 5; } else { 6; }` returning `Num(5)`.
- Test that `if (0) { x = 2; }` returns `Num(0)` and leaves the store empty.
- Test `else if` chains, since project 3a supports them.
- Test the multiplication loop: `x = 2; y = 3; r = 0; while (y) { r = r + x ; y = y - 1; }` returns `Num(0)` and leaves `x -> Num(2)`, `y -> Num(0)`, and `r -> Num(6)`. Then `r;` returns `Num(6)`, matching `jsconsole0.png`.
- Test that `while (0) { x = 1; }` never runs its body.
- Test failures: `while (z) { }` and `if (z) { }` with `z` undefined, and `1 / 0;` and `1 % 0;`.
- Test that the store carries over between two separate inputs evaluated against the same store.

### Done when
- [x] `sbt test` passes.
- [x] Conditional, loop, and REPL implementation is pushed to `victor-implementation`.
- [ ] The work is merged into `main`.

## Submission

Once Phase 2 is merged, Victor submits:

1. Confirm the repo is still private and the tutor, TA, and instructor still have access.
2. Tag the final commit and push the tag:

   ```bash
   git tag p3b
   ```

   ```bash
   git push origin p3b
   ```

3. Post the full repo URL, the tag `p3b` or the 7-digit commit hash, and both team members' names on Sakai. Only one submission per team is needed.
