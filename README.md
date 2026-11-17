# MiniJS — COMP 371 Project 3

MiniJS is a Scala interpreter for integer expressions, variables, assignments,
blocks, `if`/`else` (including `else if`), and `while` loops. It uses Scala parser
combinators and a JLine REPL.

Team: Victor Dodan and Jackson Horan.

## Run

Use JDK 25 (as in CI) and sbt. The build selects Scala 3.8.4.
From the repository root:

```bash
sbt run
```

Enter a program, then **press Enter on a blank line to execute it**. This also
applies to single-line programs. `minijs> ` starts a new program; `...> ` continues
the buffered program. Ctrl-C discards pending input. Ctrl-D exits, evaluating any
pending program first.

To evaluate a program directly, quote it inside the sbt command so semicolons
are passed to MiniJS:

```bash
sbt 'run "x = 2; y = 3; r = 0; while (y) { r = r + x; y = y - 1; } r;"'
```

The result is `Success(Num(6))`.

## Example session

This excerpt omits the AST, size/height, JSON, unparsed source, and repeated
memory lines that the REPL also displays. Each `...>` blank line submits a program.
Memory entry order may vary.

```text
Memory: Map()
minijs> x = 2; y = 3; r = 0; while (y) { r = r + x; y = y - 1; }
...>
It evaluates to Success(Num(0))
Memory: Map(r -> Num(6), x -> Num(2), y -> Num(0))
minijs> r;
...>
It evaluates to Success(Num(6))
Memory: Map(r -> Num(6), x -> Num(2), y -> Num(0))
minijs> z;
...>
It evaluates to Failure(java.lang.NoSuchFieldException: z)
Memory: Map(r -> Num(6), x -> Num(2), y -> Num(0))
minijs> if (r) { r + 1; } else { 0; }
...>
It evaluates to Success(Num(7))
Memory: Map(r -> Num(6), x -> Num(2), y -> Num(0))
```

This reproduces the loop and subsequent variable lookup in `jsconsole0.png`.

## Evaluation rules

- Values are `Num(Int)`; arithmetic uses integer operations.
- Assignments create or update names in one mutable store per REPL session.
- Assignments and loops return `Num(0)` as void.
- Blocks execute in order and return their last value; empty blocks return `Num(0)`.
- Zero guards are false; all nonzero guards are true. Conditionals return the
  selected branch's value. Loops recheck the guard after every iteration.
- Undefined variables fail with `NoSuchFieldException`; division or remainder by
  zero fails with `ArithmeticException`. A top-level `Try` reports runtime failures
  without ending the REPL. Earlier updates remain, and later statements in the
  failed program do not run.
- Syntax errors display a location and leave memory unchanged.

The assignment's integer and void rules apply where they differ from JavaScript
(for example, assignment returns void and integer division by zero fails).

## Verify

```bash
sbt test
```

The suite covers parsing, AST rendering, arithmetic, all five imperative
constructs, nested programs, skipped branches, zero and negative guards, failures,
50,000 loop iterations, persistent REPL memory, and recovery after errors.
It also covers the assignment's `{ x = 7; x; }` block and screenshot loop examples.

### Verified results

- `sbt test`: **161 tests passed** across six suites.
- Interactive `sbt run`: **42 live checks passed**, covering the assignment
  examples, arithmetic, conditional branches, nested loops, 50,000 iterations,
  persistent memory, recovery from syntax and runtime errors, pending input at
  EOF, and independent memory in a new session.
- The screenshot loop returns `Success(Num(0))` with `x=2`, `y=0`, and `r=6`;
  a separate `r;` submission returns `Success(Num(6))`.
- Ctrl-C was checked separately: it discards pending input and the REPL continues.
  In the verification environment, sbt later returned exit status 1 after that
  interrupt; normal Ctrl-D shutdown returned status 0.

The live checks were performed against the running REPL; they are separate from
the committed ScalaTest suite. No implementation changes followed verification.

## Project 3b status

The implementation on `victor-implementation` covers the published rubric:

| Requirement | Implementation and verification |
|---|---|
| Variable | Store lookup; undefined names produce a failure |
| Assignment | Creates or updates names; returns `Num(0)` |
| Conditional | Evaluates only the selected branch and returns its value |
| Loop | Rechecks the guard, updates memory, and returns `Num(0)` |
| Block | Executes in order and returns its last value |
| Testing | Evaluator, parser, rendering, REPL, and failure cases |
| REPL integration | Persistent memory, memory display, results, and error recovery |

The Project 3b assignment does not list extra credit. JLine, multiline input, and
`else if` support are retained from Project 3a.

## Submission

Remaining steps:

- [ ] Review and merge `victor-implementation` into `main`.
- [ ] Confirm the instructor, TA, and tutor have access to the private repository.
- [ ] Select the final merged commit's seven-character hash, or create and push `p3b`.
- [ ] Have one team member submit the repo URL, hash or tag, and both team names on Sakai.


Merge the completed `victor-implementation` branch into the group repo's `main`
after review. Before submitting, confirm course staff have access to the private
repository. One team member submits the complete repository URL, both team
members' names, and the final seven-character commit hash **or** an explicitly
created `p3b` tag on Sakai. If using a tag, create and push it at the final commit
after merging:

```bash
git tag p3b
git push origin p3b
```

See [WORKSPLIT_3B.md](WORKSPLIT_3B.md) for the implementation plan and status.
