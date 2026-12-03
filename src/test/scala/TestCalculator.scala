package edu.luc.cs.laufer.cs371.expressions

import java.io.ByteArrayOutputStream
import org.scalatest.funsuite.AnyFunSuite
import org.jline.reader.{EndOfFileException, UserInterruptException}

class TestCalculator extends AnyFunSuite:

  private def captureOutput(action: => Unit): String =
    val output = new ByteArrayOutputStream
    Console.withOut(output)(action)
    output.toString("UTF-8").replace("\r\n", "\n")

  test("a program displays its input, AST, JSON, and formatted source") {
    val output = captureOutput(Calculator.processExpr("x = 5; y = 7;"))
    assert(output.startsWith("Memory: Map()\nYou entered: x = 5; y = 7;\n"))
    assert(output.contains("The abstract syntax tree is: Block(List(Assign(List(x),Constant(5)), Assign(List(y),Constant(7))))"))
    assert(output.contains("The JSON structure corresponding to the AST is:\n"))
    assert(output.contains("\"Assign\""))
    assert(output.contains("The unparsed statements are:\n{\n  x = 5;\n  y = 7;\n}\n"))
    assert(output.contains("It evaluates to Success(Num(0))"))
    assert(output.startsWith("Memory: Map()\n"))
    assert(output.contains("x -> Num(5)"))
    assert(output.contains("y -> Num(7)"))
    assert(!output.contains("UnsupportedOperationException"))
  }

  test("a loop executes and displays its result and final memory") {
    val output = captureOutput(Calculator.processExpr("x = 2; while (x) { x = x - 1; }"))
    assert(output.contains("  while (x) {\n    x = (x - 1);\n  }"))
    assert(output.endsWith("It evaluates to Success(Num(0))\nMemory: Map(x -> Num(0))\n"))
  }

  test("division by zero displays a runtime failure") {
    val output = captureOutput(Calculator.processExpr("3 / 0;"))
    assert(output.contains("The unparsed statements are:\n{\n  (3 / 0);\n}\n"))
    assert(output.contains("It evaluates to Failure(java.lang.ArithmeticException:"))
  }

  test("syntax errors include a message, location, source, and caret") {
    val output = captureOutput(Calculator.processExpr("x = ;"))
    assert(output.contains("Parse error at line 1, column 5: "))
    assert(output.contains("expected"))
    assert(output.contains("x = ;\n    ^\n"))
    assert(!output.contains("The abstract syntax tree is:"))
  }

  test("errors report the location within multiline input") {
    val output = captureOutput(Calculator.processExpr("x = 1;\ny = ;"))
    assert(output.contains("Parse error at line 2, column 5: "))
    assert(output.contains("y = ;\n    ^\n"))
  }

  test("invalid input does not prevent processing the next program") {
    val output = captureOutput {
      Calculator.processExpr("x = ;")
      Calculator.processExpr("x = 9;")
    }
    assert(output.indexOf("Parse error") < output.indexOf("You entered: x = 9;"))
    assert(output.contains("The unparsed statements are:\n{\n  x = 9;\n}\n"))
  }

  test("command-line arguments use the same program output") {
    val output = captureOutput(Calculator.main(Array("x", "=", "5;")))
    assert(output.contains("The unparsed statements are:\n{\n  x = 5;\n}\n"))
    assert(!output.contains("minijs> "))
  }

  test("multiline programs are buffered until a blank line") {
    val lines = Iterator("if (1) {", "  x = 5;", "}", "")
    var prompts = Vector.empty[String]
    val output = captureOutput {
      Calculator.runRepl { prompt =>
        prompts = prompts :+ prompt
        if lines.hasNext then lines.next()
        else throw new EndOfFileException()
      }
    }
    assert(prompts == Vector("minijs> ", "...> ", "...> ", "...> ", "minijs> "))
    assert(output.startsWith("Memory: Map()\nYou entered: if (1) {\n  x = 5;\n}\n"))
    assert(!output.contains("Parse error"))
    assert(output.contains("  if (1) {\n    x = 5;\n  }"))
  }

  test("blank input is ignored and whitespace-only lines submit pending input") {
    val lines = Iterator("", "   ", "x = 1;", " \t", "x = 2;", "")
    val output = captureOutput {
      Calculator.runRepl { _ =>
        if lines.hasNext then lines.next() else throw new EndOfFileException()
      }
    }
    assert(output.sliding("You entered:".length).count(_ == "You entered:") == 2)
    assert(output.contains("You entered: x = 1;\n"))
    assert(output.contains("You entered: x = 2;\n"))
  }

  test("a submitted multiline error reports its line and the next program still works") {
    val lines = Iterator("x = 1;", "y = ;", "", "x = 9;", "")
    val output = captureOutput {
      Calculator.runRepl { _ =>
        if lines.hasNext then lines.next() else throw new EndOfFileException()
      }
    }
    assert(output.contains("Parse error at line 2, column 5:"))
    assert(output.contains("The unparsed statements are:\n{\n  x = 9;\n}\n"))
  }

  test("Ctrl-C discards the entire pending program and returns to the primary prompt") {
    var call = 0
    val output = captureOutput {
      Calculator.runRepl { prompt =>
        call += 1
        call match
          case 1 => "if (1) {"
          case 2 => throw new UserInterruptException("cancelled")
          case 3 =>
            assert(prompt == "minijs> ")
            "x = 9;"
          case 4 => ""
          case _ => throw new EndOfFileException()
      }
    }
    assert(!output.contains("if (1)"))
    assert(!output.contains("Parse error"))
    assert(output.contains("You entered: x = 9;"))
  }

  test("EOF submits pending input once, but empty EOF produces no program") {
    val lines = Iterator("x = 5;", "y = 7;")
    val output = captureOutput {
      Calculator.runRepl { _ =>
        if lines.hasNext then lines.next() else throw new EndOfFileException()
      }
    }
    assert(output.startsWith("Memory: Map()\nYou entered: x = 5;\ny = 7;\n"))
    assert(output.contains("{\n  x = 5;\n  y = 7;\n}\n"))
    assert(captureOutput(Calculator.runRepl(_ => throw new EndOfFileException())) == "Memory: Map()\n")
  }

  private def session(lines: String*): String =
    val input = lines.iterator
    captureOutput {
      Calculator.runRepl(_ => if input.hasNext then input.next() else throw new EndOfFileException())
    }

  test("the assignment loop and subsequent r input share memory across submissions") {
    val output = session(
      "x = 2; y = 3; r = 0; while (y) { r = r + x; y = y - 1; }", "", "r;", ""
    )
    assert(output.contains("It evaluates to Success(Num(0))"))
    assert(output.contains("It evaluates to Success(Num(6))"))
    val memory = output.linesIterator.filter(_.startsWith("Memory:")).toList
    assert(memory.head == "Memory: Map()")
    assert(memory.tail.forall(line =>
      line.contains("x -> Num(2)") && line.contains("y -> Num(0)") && line.contains("r -> Num(6)")
    ))
  }

  test("assignment, blocks, conditionals, and arithmetic evaluate through the REPL") {
    val output = session("x = 3;", "", "{ x = 7; x; }", "", "if (x) { x + 1; } else { 0; }", "")
    assert(output.contains("It evaluates to Success(Num(0))"))
    assert(output.contains("It evaluates to Success(Num(7))"))
    assert(output.contains("It evaluates to Success(Num(8))"))
    assert(output.endsWith("Memory: Map(x -> Num(7))\n"))
  }

  test("runtime failures keep earlier effects and allow later submissions") {
    for bad <- List("z;", "1 / 0;", "1 % 0;") do
      val output = session(s"x = 1; $bad x = 9;", "", "x = x + 1; x;", "")
      assert(output.contains("It evaluates to Failure("))
      assert(output.contains("Memory: Map(x -> Num(1))"))
      assert(output.contains("It evaluates to Success(Num(2))"))
      assert(output.endsWith("Memory: Map(x -> Num(2))\n"))
  }

  test("syntax errors do not partially execute programs or erase existing memory") {
    val output = session("x = 1;", "", "x = 9; y = ;", "", "x;", "")
    assert(output.contains("Parse error"))
    assert(output.contains("It evaluates to Success(Num(1))"))
    assert(!output.contains("x -> Num(9)"))
  }

  test("separate REPL sessions start with independent empty stores") {
    assert(session("x = 1;", "").contains("Success(Num(0))"))
    val output = session("x;", "")
    assert(output.contains("Failure(java.lang.NoSuchFieldException: x)"))
    assert(output.endsWith("Memory: Map()\n"))
  }

  test("memory is displayed before the primary prompt and after evaluation") {
    var call = 0
    val output = captureOutput {
      Calculator.runRepl { prompt =>
        call += 1
        println("READ " + prompt)
        call match
          case 1 => "x = 3;"
          case 2 => ""
          case _ => throw new EndOfFileException()
      }
    }
    assert(output.startsWith("Memory: Map()\nREAD minijs> "))
    assert(output.contains("It evaluates to Success(Num(0))\nMemory: Map(x -> Num(3))\n"))
    assert(output.contains("Memory: Map(x -> Num(3))\nREAD minijs> "))
  }

  private def results(output: String): List[String] =
    output.linesIterator.filter(_.startsWith("It evaluates to ")).toList

  private def lastMemory(output: String): String =
    output.linesIterator.filter(_.startsWith("Memory: ")).toList.last

  test("structure memory and returned values display nested Map instances") {
    val output = session("x = { e: 5, d: 4, c: 3, b: 2, a: { inner: {} } };", "", "x;", "")
    val value = "Ins(Map(a -> Ins(Map(inner -> Ins(Map()))), b -> Num(2), c -> Num(3), d -> Num(4), e -> Num(5)))"
    assert(lastMemory(output) == s"Memory: Map(x -> $value)")
    assert(results(output) == List("It evaluates to Success(Num(0))", s"It evaluates to Success($value)"))
    assert(!output.contains("HashMap("))
  }

  private val recordsInput = List(
    "r = {};",
    "r.course1 = {};",
    "r.course1.firstExamScore = 25;",
    "r.course1.secondExamScore = 35;",
    "r.course1.totalScore = r.course1.firstExamScore + r.course1.secondExamScore;",
    "r.course2 = r.course1;"
  )

  test("the records example runs across REPL submissions with shared nested structures") {
    val output = session(recordsInput.flatMap(line => List(line, ""))*)
    val course = "Ins(Map(firstExamScore -> Num(25), secondExamScore -> Num(35), totalScore -> Num(60)))"
    assert(results(output) == List.fill(6)("It evaluates to Success(Num(0))"))
    assert(lastMemory(output) == s"Memory: Map(r -> Ins(Map(course1 -> $course, course2 -> $course)))")
    assert(output.contains("The JSON structure corresponding to the AST is:"))
    assert(output.contains("r.course1.totalScore = (r.course1.firstExamScore + r.course1.secondExamScore);"))
    assert(!output.contains("HashMap("))
  }

  test("mutating either course alias updates the shared memory displayed by the REPL") {
    val programs = recordsInput ++ List("r.course1.firstExamScore = 99;", "r.course2.extraScore = 10;", "r.course2.firstExamScore;")
    val output = session(programs.flatMap(line => List(line, ""))*)
    val course = "Ins(Map(extraScore -> Num(10), firstExamScore -> Num(99), secondExamScore -> Num(35), totalScore -> Num(60)))"
    assert(results(output) == List.fill(8)("It evaluates to Success(Num(0))") :+ "It evaluates to Success(Num(99))")
    assert(lastMemory(output) == s"Memory: Map(r -> Ins(Map(course1 -> $course, course2 -> $course)))")
  }

  test("the linked list example sums to six through the REPL and leaves the list intact") {
    val output = session(
      "l = { head: 1, tail: { head: 2, tail: { head: 3, tail: 0 } } };", "",
      "sum = 0;", "", "curr = l;", "",
      "while (curr) { sum = sum + curr.head; curr = curr.tail; }", "", "sum;", ""
    )
    val list = "Ins(Map(head -> Num(1), tail -> Ins(Map(head -> Num(2), tail -> Ins(Map(head -> Num(3), tail -> Num(0)))))))"
    assert(results(output) == List.fill(4)("It evaluates to Success(Num(0))") :+ "It evaluates to Success(Num(6))")
    assert(lastMemory(output) == s"Memory: Map(curr -> Num(0), l -> $list, sum -> Num(6))")
    assert(output.contains(s"Memory: Map(curr -> $list, l -> $list, sum -> Num(0))"))
    assert(!output.contains("HashMap("))
  }

  test("failed field assignments preserve nested memory and allow the next REPL input") {
    for (source, error) <- List(
      ("y.a = 1;", "NoSuchFieldException: y"),
      ("x.missing.b = 1;", "NoSuchFieldException: missing"),
      ("x.a.b = 1;", "NoSuchFieldException: a"),
      ("x.a = z;", "NoSuchFieldException: z"),
      ("x.new = z;", "NoSuchFieldException: z"),
      ("x.a = 1 / 0;", "ArithmeticException: / by zero")
    ) do
      val output = session("x = { a: 7 };", "", source, "", "x.a;", "")
      assert(results(output) == List(
        "It evaluates to Success(Num(0))",
        s"It evaluates to Failure(java.lang.$error)",
        "It evaluates to Success(Num(7))"
      ), source)
      assert(lastMemory(output) == "Memory: Map(x -> Ins(Map(a -> Num(7))))", source)
      assert(output.linesIterator.filter(_.startsWith("Memory: ")).drop(1).forall(
        _ == "Memory: Map(x -> Ins(Map(a -> Num(7))))"
      ), source)
  }

  test("command-line programs display structures using the same REPL formatting") {
    val output = captureOutput(Calculator.main(Array("x = {}; x.a = { b: 3 }; x.a;")))
    assert(output.startsWith("Memory: Map()\n"))
    assert(output.contains("It evaluates to Success(Ins(Map(b -> Num(3))))"))
    assert(lastMemory(output) == "Memory: Map(x -> Ins(Map(a -> Ins(Map(b -> Num(3))))))")
    assert(!output.contains("HashMap("))
  }

end TestCalculator
