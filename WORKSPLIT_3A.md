# Project 3a Work Split

The work is split evenly by grading points: 3.5 of 7 each. Phase 1 must be finished and pushed before Phase 2 starts, because `toJson`, the unparser, and the REPL all depend on the AST and parser.

| Grading item | Points | Owner |
|---|---:|---|
| Grammar and AST | 1.5 | Jackson |
| Parser | 1.5 | Jackson |
| Testing: parser | 0.5 | Jackson |
| `toJson` | 1 | Victor |
| Unparser | 1 | Victor |
| REPL | 1 | Victor |
| Testing: `toJson`, unparser, REPL | 0.5 | Victor |
| **Total** | **7** | **3.5 each** |

## Phase 1: Jackson

### AST (`src/main/scala/ast.scala`)
- Add `Variable`, `Assign`, `Block`, `Cond`, and `Loop` to the `Expr` enum.

### Parser (`src/main/scala/ExprParser.scala`, `src/main/scala/ASTBuilder.scala`)
- Write the extended grammar in EBNF as comments above each production.
- Allow chained operators: replace `opt(...)` with `rep(...)` in `expr` and `term`, folding left so `1 - 2 - 3` groups as `(1 - 2) - 3`.
- Make numbers digits only, so `-3` parses as `UMinus(Constant(3))`.
- Add an identifier rule that rejects the keywords `if`, `else`, and `while`, and match those keywords on word boundaries so `iffy = 1;` still works.
- Add `statement`, `assignment`, `conditional`, `loop`, and `block`, plus the top-level `repl ::= statement*`.
- Remove `src/main/scala/RawBuilder.scala`, since part A does not use it.

### Keep the project compiling
- Add the new nodes to `size` and `height` in `src/main/scala/behaviors.scala`.
- Make `evaluate` return a failure for the new nodes. Evaluation itself belongs to project 3b.
- Remove the `RawBuilder` lines from `src/main/scala/Calculator.scala`.

### Tests (`src/test/scala/`)
- Add every example from the assignment to `TestFixtures.scala` as a source string paired with its expected AST.
- Test that each fixture parses to its expected AST, including `x = 3 + 4 - 5;`.
- Test that invalid programs are rejected, such as `x = ;`, `x = 5`, `if (1) x = 2;`, `while () { }`, `{ x = 1;`, and `if = 3;`.

### Extra credit
- Support successive `else if` branches.

### Done when
- [ ] `sbt test` passes.
- [ ] The work is pushed to `main`.
- [ ] Victor has been told Phase 2 can start.

## Phase 2: Victor

Start from the pushed Phase 1 code. Parse input with `ASTBuilder.parseAll(ASTBuilder.repl, input)` and reuse the fixtures in `TestFixtures.scala` rather than writing new ones.

### `toJson` (`src/main/scala/behaviors.scala`)
- Replace the generic `productElement` case, which fails on variable names and block lists, with a case for each new node.
- The output should be nested JSON objects.

### Unparser (`src/main/scala/behaviors.scala`)
- Add an `unparse` behavior that converts an AST back to MiniJS source.
- Print expressions as infix, with parentheses around every binary expression.
- Put every statement on its own line.
- Indent by two spaces per nesting level.
- Format conditionals like this:

  ```
  if (...) {
    ...
  } else {
    ...
  }
  ```

### REPL (replaces `src/main/scala/Calculator.scala`)
- Prompt with `minijs> `.
- For each input, print the entered text, the parsed AST, the JSON, and the unparsed source.
- Print an error and keep running when input does not parse.
- Update `README.md` with how to run it.

### Tests (`src/test/scala/`)
- Test `toJson` on the fixtures.
- Test the unparser's exact formatting on nested statements.
- Test that unparsing a fixture and parsing the result gives the same AST.

### Extra credit
- Use jline for input (`"org.jline" % "jline" % "4.4.8"`).
- Support multi-line input: join lines until the user enters a blank line.

### Done when
- [ ] `sbt test` passes.
- [ ] The work is pushed to `main`.

## Submission

Once Phase 2 is merged, Victor submits:

1. Confirm the repo is private and the tutor, TA, and instructor have been invited.
2. Tag the final commit and push the tag:

   ```bash
   git tag p3a
   ```

   ```bash
   git push origin p3a
   ```

3. Post the full repo URL and both team members' names on Sakai. Only one submission per team is needed.
