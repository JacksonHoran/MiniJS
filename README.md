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

## Submission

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
