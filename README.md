# MiniJS — COMP 371 Project 3

MiniJS is a Scala interpreter with integer expressions, variables, assignments,
blocks, conditionals, loops, and mutable structures (records). Structures support
nested field selection, replacing existing fields, adding fields, and shared
references. Parsing uses Scala parser combinators; the REPL uses JLine.

Team: Victor Dodan and Jackson Horan.

## Run

Use JDK 25 (as in CI) and sbt. The build selects Scala 3.8.4.
From the repository root:

```bash
sbt run
```

Enter a program, then **press Enter on a blank line to execute it**, including for
single-line programs. `minijs> ` starts a program; `...> ` continues buffered input.
Ctrl-C discards pending input. Ctrl-D exits, evaluating pending input first.

For a command-line program, quote it inside the sbt command so MiniJS receives
the semicolons:

```bash
sbt 'run "l = { head: 1, tail: { head: 2, tail: { head: 3, tail: 0 } } }; sum = 0; curr = l; while (curr) { sum = sum + curr.head; curr = curr.tail; } sum;"'
```

The result is `Success(Num(6))`.

## Structure syntax

```javascript
x = { a: 3 + 4, b: 5 + 6 };
x.a;
x.a = 9;
x.c = 13;
list = { head: 1, tail: { head: 2, tail: { head: 3, tail: 0 } } };
list.tail.tail.head = 4;
```

The first selection returns `Num(7)`. The updates replace `a`, add `c`, and set the
third list node's `head` to 4. Field names follow the variable identifier rule;
`if`, `else`, and `while` are reserved. A repeated field name keeps its last AST
entry. Structures are unparsed inline, selections use dots, and assignments show
the full field path. JSON includes `Struct`, `Select`, and assignment paths.

## Course records example

Enter these statements, then submit a blank line. They also work as separate
submissions in the same REPL session:

```javascript
r = {};
r.course1 = {};
r.course1.firstExamScore = 25;
r.course1.secondExamScore = 35;
r.course1.totalScore = r.course1.firstExamScore + r.course1.secondExamScore;
r.course2 = r.course1;
```

Each assignment returns `Success(Num(0))`. Final memory is:

```text
Memory: Map(r -> Ins(Map(course1 -> Ins(Map(firstExamScore -> Num(25), secondExamScore -> Num(35), totalScore -> Num(60))), course2 -> Ins(Map(firstExamScore -> Num(25), secondExamScore -> Num(35), totalScore -> Num(60))))))
```

Both course fields refer to the same structure. After `r.course1.firstExamScore = 99;`,
reading `r.course2.firstExamScore;` returns `Success(Num(99))`.

## Linked list REPL example

Start a fresh session for this excerpt. AST, size/height, JSON, unparsed source,
and intermediate/repeated memory lines are omitted. Each blank `...>` line
submits the preceding program. Memory fields are printed in alphabetical order.

```text
Memory: Map()
minijs> l = { head: 1, tail: { head: 2, tail: { head: 3, tail: 0 } } };
...>
It evaluates to Success(Num(0))
minijs> sum = 0;
...>
It evaluates to Success(Num(0))
minijs> curr = l;
...>
It evaluates to Success(Num(0))
minijs> while (curr) { sum = sum + curr.head; curr = curr.tail; }
...>
It evaluates to Success(Num(0))
minijs> sum;
...>
It evaluates to Success(Num(6))
Memory: Map(curr -> Num(0), l -> Ins(Map(head -> Num(1), tail -> Ins(Map(head -> Num(2), tail -> Ins(Map(head -> Num(3), tail -> Num(0))))))), sum -> Num(6))
```

This matches the linked list behavior in `jsconsole_3C.png`. The list is unchanged;
`curr` reaches its terminating `0`.

## Evaluation and failures

- Values are integers (`Num`) or structures (`Ins`). Each structure holds a mutable
  map, just like top-level memory. Assigning a structure shares its reference.
- Assignments create or update variables or the final field and return `Num(0)`.
  Intermediate fields must already exist and hold structures. Resolve the target
  before evaluating the right side; update only after both succeed.
- Zero is false; nonzero integers and all structures (including `{}`) are true.
- Blocks return their last value, or `Num(0)` when empty. Conditionals return the
  selected branch's value. Loops recheck the guard and return `Num(0)`.
- Missing variables/fields and selecting or assigning through numbers fail with
  `NoSuchFieldException`. Arithmetic on a structure fails with `IllegalArgumentException`;
  integer division/remainder by zero fails with `ArithmeticException`.
- A top-level `Try` reports runtime failures and the REPL continues. The failed
  assignment does not modify its target. Earlier successful statements keep their
  effects; later statements in the failed program do not execute.
- Syntax errors report a location and do not evaluate any of that input.
- Memory persists between submissions and is displayed before the primary prompt
  and after processing. Nested maps print as `Ins(Map(...))`, including returned values.

For example, after `x = { a: 7 };`, entering `x.a = z;` reports
`Failure(java.lang.NoSuchFieldException: z)`. The next `x.a;` still returns
`Success(Num(7))`.

## Known limitations and differences from JavaScript

- **Circular structures are unsupported by the display code.** `a = {}; a.self = a;`
  succeeds during evaluation but printing memory causes `StackOverflowError`.
  sbt may still report exit status 0, so that exit status alone does not establish
  success. Cycles are excluded by the team's implementation scope, not by an
  explicit exclusion in the assignment PDF. Shared references without cycles work.
- `{}` alone is an empty block; `{};` is rejected. Use `x = {};` to create an empty
  structure or `({});` to evaluate one as an expression statement. A nonempty
  literal such as `{ a: 1 };` is accepted; the unparser adds parentheses.
- MiniJS uses integer arithmetic and void assignments (`Num(0)`). Missing fields
  fail rather than yielding JavaScript's `undefined`. Numbers are 32-bit integers.
- In prior terminal checks, Ctrl-C discarded pending input and the REPL continued,
  but sbt later returned exit status 1 after the interrupt. Normal Ctrl-D exits
  successfully.
- Methods and inheritance are optional Project 3c extra credit and are not implemented.

## Verification and Project 3c status

```bash
sbt clean test
```

All **270 tests pass across six suites**. Coverage includes the parser, AST/JSON,
unparser, Project 3b behavior, structure creation/selection, nested updates, field
addition, aliases, error ordering, unchanged targets after failures, and REPL
transcripts for both Project 3c examples.

Separately, **31 live REPL submissions passed under `sbt run`**, including both
extended examples, alias updates, nested field assignment, syntax/runtime errors,
and subsequent successful inputs. Normal shutdown returned status 0. The cycle
limitation above was reproduced separately and is not counted as a passing check.

| Project 3c requirement | Implementation | Verification |
|---|---|---|
| Structure creation | `Struct`, `Ins`, mutable field maps | Evaluator and parser tests |
| Field selection | Nested `Select` nodes | Evaluator, parser, rendering tests |
| Existing field assignment | Resolve path and replace final value | Evaluator and REPL tests |
| New field addition | Insert final field into existing parent | Evaluator and REPL tests |
| Testing | Six ScalaTest suites | 270 passing tests |
| REPL integration | Persistent store, nested formatting, recovery | Both extended examples and 31 live submissions |

The Project 3c implementation is on `victor-implementation`; its merge and
submission remain pending. Project 3a/3b features are retained. Earlier work and
completion history are recorded in [WORKSPLIT_3A.md](WORKSPLIT_3A.md) and
[WORKSPLIT_3B.md](WORKSPLIT_3B.md). See [WORKSPLIT_3C.md](WORKSPLIT_3C.md) for
Project 3c ownership and status.

## Project 3c submission

- [ ] Review and merge `victor-implementation` into the group repository's `main`.
- [ ] Confirm the repository is private and course staff have access.
- [ ] Choose the final seven-character commit hash **or** create and push `p3c`.
- [ ] Have one team member submit the full repo URL, hash or tag, and both team names on Sakai.

If using the tag, create it at the final merged commit:

```bash
git tag p3c
git push origin p3c
```

Only one Sakai submission per team is required. A GitHub release is optional;
the assignment accepts a commit hash or tag.
