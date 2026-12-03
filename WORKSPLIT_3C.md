# Project 3c Work Split

Project 3c adds structures (records) to MiniJS: creating them, selecting fields, assigning to existing fields, and adding new fields. The work is split evenly by grading points: 3.5 of 7 each. Phase 1 must be finished and pushed before Phase 2 starts, because field assignment and the REPL depend on the new grammar, AST, and `Ins` value.

Project 3b must be finished first. Both phases build on its evaluator and REPL.

| Grading item | Points | Owner |
|---|---:|---|
| Structure creation | 1 | Jackson |
| Field selection | 1 | Jackson |
| Testing: grammar, parser, unparser, creation, selection | 1.5 | Jackson |
| Assignment to existing field | 1 | Victor |
| Addition of field to structure | 1 | Victor |
| Integration with REPL | 1 | Victor |
| Testing: field assignment, aliasing, REPL | 0.5 | Victor |
| **Total** | **7** | **3.5 each** |

## Current status

Phase 1 is merged into `main` at `3ef4df8`. Phase 2 implementation and tests are
pushed to `victor-implementation` in `c89bf75` and `afd2f96`. Documentation is
updated for Project 3c, including both extended examples and known limitations.
Merging Phase 2, confirming course staff access, and submitting remain pending.

Verification: a clean build passes all **270 tests across six suites**; **31 live
REPL submissions** pass, including the records and linked list examples, aliases,
invalid paths, syntax failures, and error recovery. Circular memory printing was
checked separately and produces `StackOverflowError`; it remains unsupported and
is documented in the README. The assignment PDF does not explicitly exclude cycles.

## Shared design

Both phases follow these rules so the pieces fit together.

### Grammar

```
factor     ::= ident { "." ident }* | number | "+" factor | "-" factor | "(" expr ")" | struct
struct     ::= "{" "}" | "{" field { "," field }* "}"
field      ::= ident ":" expr
assignment ::= ident { "." ident }* "=" expr ";"
```

- Field names use the same `ident` rule as variables, so `if`, `else`, and `while` cannot be field names.
- The parser tries a block before a structure expression statement. `{}` and `{ x = 1; }` parse as `Block`; a nonempty literal such as `{ a: 1 };` falls back to a structure expression. Use `x = {};` or `({});` for an empty structure.

### AST (`src/main/scala/ast.scala`)

| Node | Meaning |
|---|---|
| `Struct(fields: ListMap[String, Expr])` | `{ a: 3 + 4, b: 5 }`. `ListMap` is immutable and keeps source order for the unparser. A repeated field name keeps its last value, as in JavaScript. |
| `Select(target: Expr, field: String)` | One `.field`. Chains nest, so `list.tail.head` is `Select(Select(Variable(list), tail), head)`. |
| `Assign(left: List[String], right: Expr)` | Replaces `Assign(left: String, ...)`. The list holds the root variable followed by zero or more field names, so `x = 1;` is `Assign(List(x), ...)` and `x.a.b = 1;` is `Assign(List(x, a, b), ...)`. |

### Values (`src/main/scala/values.scala`)

- Add `case Ins(fields: Store)` to `Value`, next to `Num`. A structure at runtime has the same type as top-level memory, a mutable map from names to values.
- Assigning a structure copies the reference, not the map. After `r.course2 = r.course1;`, both fields hold the same `Ins`, so a later change through either name shows up in both. JavaScript behaves the same way, and this falls out of storing the `Ins` value as is.
- The course's [records example](https://github.com/lucproglangcourse/misc-scala/tree/master/src/main/scala/records) is different on purpose. It stores an immutable map of mutable `Cell`s and creates records with `new C`, whose class fixes the fields. The assignment asks for a mutable map without cells and for adding new fields, so follow the assignment wherever the two differ.

### What each construct evaluates to

| Construct | Result |
|---|---|
| Struct | A new `Ins` holding each field's value. Fields are evaluated in source order. |
| Select | The field's value. Throws `NoSuchFieldException(field)` if the target is not an `Ins` or has no such field |
| Assignment, any form | `Num(0)`, which stands for void, as in project 3b |
| Assignment to `x.f` where `x.f` exists | Replaces the field's value in `x`'s map |
| Assignment to `x.f` where `x.f` does not exist | Adds the field to `x`'s map |
| Assignment to `x.a.f` where `x` or `x.a` is missing or not an `Ins` | Throws `NoSuchFieldException` and changes nothing |

### Evaluation order
- In `e1 + e2` and the other binary operators, evaluate `e1` first, then `e2`. The 3b evaluator already does this.
- In an assignment, find the target first: look up the root variable and follow every field but the last. Only then evaluate the right side, and set the field last of all. The course's [records case study (section 7.5)](https://lucproglangcourse.github.io/50-representationinterpretation.html#case-study-a-simple-imperative-language-with-records) gives this order, and JavaScript uses it too. Because MiniJS expressions have no side effects, the order only decides which error is reported. In `y.a = z;` with both names undefined, the failure names `y`, as Chrome's does. Either way, a failed assignment changes nothing.
- Plain `x = e;` has no path to follow, so it works exactly as in 3b.

### Guards and arithmetic
- A guard is true if it is a nonzero `Num` or any `Ins`, so `while (curr)` stops when `curr` reaches the `0` at the end of a list. In JavaScript every object is truthy, even `{}`. The course's records example does the same: its `while` treats every record as true.
- Arithmetic on an `Ins` throws `IllegalArgumentException`. JavaScript would produce a string or `NaN` instead, but our only scalar values are `Int`s.

### Matching JavaScript
The assignment says our interpreter should behave like Chrome's JavaScript console. `jsconsole_3C.png` in the repo root is the screenshot the assignment provides. It runs the linked list example:

![Chrome JavaScript console summing a linked list](jsconsole_3C.png)

```
> l = { head: 1, tail: { head: 2, tail: { head: 3, tail: 0 } } }
< Object {head: 1, tail: Object}
> sum = 0
< 0
> curr = l
< Object {head: 1, tail: Object}
> while (curr) { sum = sum + curr.head ; curr = curr.tail ; }
< 0
> sum
< 6
```

Our REPL should print `Success(Num(0))` for each assignment and the loop, and `Success(Num(6))` for `sum;`. As in project 3b, Chrome prints the assigned value for an assignment, but the assignment says assignment returns void. Where the two disagree, follow the assignment.

JavaScript returns `undefined` when a field is missing, and our values have no `undefined`, so we fail instead.

## Phase 1: Jackson

Work on a new branch, `p3c-jackson`. Phase 1 must not wait on anything from Victor.

### AST and parser (`ast.scala`, `ExprParser.scala`, `ASTBuilder.scala`)
- Add `Struct` and `Select`, and change `Assign` to take a `List[String]`, as described under Shared design.
- Add `struct` and `field` productions with an `on...` hook for each, and add `struct` and the `ident { "." ident }*` form to `factor`. Fold the selectors left into nested `Select` nodes.
- Change `assignment` to accept `ident { "." ident }*` on the left.
- Write each new or changed production in EBNF as a comment above it.

### Values and evaluator (`values.scala`, `behaviors.scala`)
- Add `Ins` to `Value`.
- **Struct:** evaluate each field in order into a new mutable map and return `Ins` of it.
- **Select:** evaluate the target and look up the field, failing as described under Shared design.
- Make guards use the truthiness rule above, and make arithmetic on an `Ins` throw `IllegalArgumentException`.
- **Assign:** keep the one-name case, `Assign(List(x), r)`, working as in project 3b. Leave assignment with field names throwing `UnsupportedOperationException` for Victor.

### Keep the project compiling
- Add `Struct` and `Select` to `size`, `height`, and `toJson`, and update the `Assign` cases for the list of names. In JSON, write the left side of an assignment as an array of names.
- **Unparser:** print a struct inline as `{ a: (3 + 4), b: 5 }` and an empty one as `{}`. Print a selection as `x.a.b` and an assignment as `x.a.b = 3;`.

### Tests (`src/test/scala/`)
- Add the assignment's examples to `TestFixtures.scala` as a source string paired with its expected AST: `x = { a: 3 + 4, b: 5 + 6 };`, the `list = ...` example, `x.a;`, `list.tail.tail.head;`, `x.a = 9;`, `x.c = 13;`, and `list.tail.tail.head = 4;`.
- Test that each fixture parses to its expected AST, that unparsing it and parsing the result gives the same AST, and that `toJson` handles it.
- Test that `{}` as a statement is still an empty `Block`, and that `x = {};` assigns an empty `Struct`.
- Test that `{ a: 1 };` parses as an expression statement holding a `Struct`, since the block parser fails at `:` and the parser falls back to an expression. `{};` stays a parse error, as in 3a: the parser reads `{}` as a block, then finds a stray `;`. JavaScript accepts `{};`, so mention this in the README.
- Test that invalid programs are rejected, such as `x = { a };`, `x = { a: 1, };`, `x = { , };`, `x = { 1: 2 };`, `x. = 1;`, `x.1 = 2;`, `.a = 1;`, and `x = { if: 1 };`.
- Test evaluation: `x = { a: 3 + 4, b: 5 + 6 }; x.a;` returns `Num(7)`, `list.tail.tail.head;` returns `Num(3)`, and `x = {};` stores an empty `Ins`.
- Test that a struct's fields are evaluated against the store, as in `y = 2; x = { a: y };`.
- Test that selecting a missing field, selecting from a number, and doing arithmetic on a structure all fail.
- Test that a struct is truthy, so `if ({}) { x = 1; }` sets `x`.

### Done when
- [x] `sbt test` passes.
- [x] The work is pushed and merged into `main`.
- [x] Phase 2 builds on the merged Phase 1 implementation.

## Phase 2: Victor

Start from the merged Phase 1 code. Reuse the fixtures in `TestFixtures.scala` and the helpers in `TestEvaluator.scala` rather than writing new ones.

### Evaluator (`src/main/scala/behaviors.scala`)
- **Assignment to a field:** for `Assign(x :: fields, r)` with at least one field, look up `x` and follow every field but the last. Each step must be an `Ins`, or the assignment throws `NoSuchFieldException`. Then evaluate `r`. Set the last field in the final map, which either replaces an existing field or adds a new one, and return `Num(0)`. This follows the order under Shared design.
- Set the field only after both the path and the right side succeed, so a failed assignment changes nothing.

### REPL (`src/main/scala/Calculator.scala`)
- Show structures in memory the way the assignment does: `Ins(Map(head -> Num(1), tail -> Num(0)))`. Printing the mutable map directly shows `Ins(HashMap(...))` instead.
- Run both extended examples from the assignment through the REPL and check that memory matches: the `r.course1` records example and the linked list example.
- Update `README.md` with the new syntax and an example session.

### Tests (`src/test/scala/`)
- Test that `x = { a: 3 + 4, b: 5 + 6 }; x.a = 9;` changes `a` to 9 and leaves `b` alone.
- Test that `x.c = 13;` adds `c` to `x`.
- Test that `list.tail.tail.head = 4;` changes the third node.
- Test the records example: `r = {}; r.course1 = {}; r.course1.firstExamScore = 25; ...` ends with `totalScore -> Num(60)` in both `course1` and `course2`.
- Test aliasing: after `r.course2 = r.course1;`, setting `r.course1.firstExamScore = 99;` also changes `r.course2.firstExamScore`.
- Test the linked list example from `jsconsole_3C.png`: the loop returns `Num(0)` and `sum;` returns `Num(6)`, with `curr -> Num(0)` afterward.
- Test failures: `y.a = 1;` with `y` undefined, `x = 5; x.a = 1;`, `x = {}; x.a.b = 1;`, and `x = {}; x.a = z;` with `z` undefined. Each should leave memory unchanged.
- Test evaluation order: `y.a = z;` with both undefined fails naming `y`, not `z`.
- Test that the REPL prints structures as `Ins(Map(...))`.
- Feed both extended examples to `runRepl` line by line in `TestCalculator`, and check the final `Memory:` line and `It evaluates to Success(Num(6))` for `sum;`. These are the transcripts the grader will compare against, so test them through the REPL, not only through `evaluate`.

### Done when
- [x] `sbt test` passes.
- [x] Implementation and tests are pushed to `victor-implementation`.
- [x] README syntax, examples, verification, and limitations are updated.
- [x] The work is merged into `main`.

## Design notes and known limitations

- The assignment's sample output wraps nodes in `Fix(...)` because the instructor's solution uses Droste. We skipped Droste in project 3a, so our output has no `Fix`. The assignment says parsed output does not have to match exactly.
- A structure that contains itself, such as `a = {}; a.self = a;`, is legal in JavaScript. Verification confirmed that it causes `StackOverflowError` while printing memory; sbt may still exit with status 0. Cycles are outside the team's implementation scope, which is not an explicit assignment exclusion. This limitation is documented in the README.

## Submission

Once Phase 2 is merged, Victor submits:

1. Confirm the repo is still private and the tutor, TA, and instructor still have access.
2. Tag the final commit and push the tag:

   ```bash
   git tag p3c
   ```

   ```bash
   git push origin p3c
   ```

3. Post the full repo URL, the tag `p3c` or the 7-digit commit hash, and both team members' names on Sakai. Only one submission per team is needed.

## Extra credit

Methods and inheritance are optional and hard. Decide whether to attempt them only after both phases are merged.

# Project Resources (MiniJS Structures)
 
Reference links from the assignment description, grouped by how they relate to the work. The project adds structure creation, field selection, field assignment and field addition to the MiniJS language by extending the grammar, AST, unparser and interpreter.
 
## Background Concepts (Learning Objectives)
 
These are the concepts the assignment expects us to understand. They're useful when reasoning about where a change belongs in the pipeline.
 
- [The Compilation Tool Chain](http://en.wikipedia.org/wiki/Compiler)
  Overview of the stages a program passes through from source text to execution. Helps place each part of this project (lexer, parser, AST, interpreter) in context.
- [Lexical Analysis (Tokenization)](http://en.wikipedia.org/wiki/Lexical_analysis)
  How raw source text is broken into tokens. Relevant because the new syntax introduces tokens such as `{`, `}`, `:`, `,` and `.` that the lexer must recognize.
- [Syntax Analysis (Parsing)](http://en.wikipedia.org/wiki/Parsing)
  How a sequence of tokens is turned into a structured tree. This is the core of the grammar changes, where `factor` and `assignment` are extended and a new `struct` rule is added.
- [EBNF (Extended Backus–Naur Form)](http://en.wikipedia.org/wiki/Extended_Backus%E2%80%93Naur_Form)
  The notation the assignment uses to specify the new grammar rules (`struct`, `field`, the updated `factor` and `assignment`). Read this to interpret the `{ ... }*` repetition and `|` alternatives correctly.
- [Interpreter Pattern](http://en.wikipedia.org/wiki/Interpreter_pattern)
  The design pattern behind representing programs as AST nodes and evaluating them recursively. Guides how the new `Struct` and `Select` nodes and the updated `Assign` node should fit into the existing evaluator.
- [Structural Operational Semantics](http://en.wikipedia.org/wiki/Operational_semantics#Structural_operational_semantics)
  A formal way of defining what each language construct means in terms of evaluation steps. Useful for pinning down the exact behavior of field selection, assignment to existing fields and addition of new fields.
## Primary Course Reference
 
- [Case Study, a Simple Imperative Language with Records](https://lucproglangcourse.github.io/50-representationinterpretation.html#case-study-a-simple-imperative-language-with-records)
  The course text section that the first extended example (nested records with `r.course1`, `r.course2`, exam scores) is adapted from. It defines L-values and R-values and gives the evaluation order the Shared design follows. The old `representationinterpretation.html` URL now returns 404.
- [Records example code (misc-scala)](https://github.com/lucproglangcourse/misc-scala/tree/master/src/main/scala/records)
  The case study's implementation. `mainSimple.scala` is the `r.course1` example and `mainRecursive.scala` is a linked list sum. It uses `Selection(receiver, field)` like our `Select`, but stores cells and fixes the fields per class, which this assignment replaces with a mutable map.
- [Structured Operational Semantics (course text, section 7.4.3)](https://lucproglangcourse.github.io/50-representationinterpretation.html#structured-operational-semantics-sos)
  The semantics that section 7.5 extends. `WORKSPLIT_3B.md` links the old URL.
## Extra Credit (Hard)
 
- [Methods (misc-scala objects example)](https://github.com/lucproglangcourse/misc-scala/tree/master/src/main/scala/objects)
  Course example code on modeling objects in Scala. Starting point for the optional extra credit of adding methods to structures.
- [Inheritance (miniool-scala)](https://github.com/lucproglangcourse/miniool-scala)
  A small object-oriented language implementation from the course. Starting point for the optional extra credit of adding inheritance.
