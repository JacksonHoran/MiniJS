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
    assert(output.startsWith("You entered: x = 5; y = 7;\n"))
    assert(output.contains("The abstract syntax tree is: Block(List(Assign(x,Constant(5)), Assign(y,Constant(7))))"))
    assert(output.contains("The JSON structure corresponding to the AST is:\n"))
    assert(output.contains("\"Assign\""))
    assert(output.endsWith("The unparsed statements are:\n{\n  x = 5;\n  y = 7;\n}\n"))
    assert(!output.contains("evaluates to"))
    assert(!output.contains("UnsupportedOperationException"))
  }

  test("a loop is printed without attempting to execute it") {
    val output = captureOutput(Calculator.processExpr("while (1) { x = x + 1; }"))
    assert(output.contains("  while (1) {\n    x = (x + 1);\n  }"))
    assert(!output.contains("Failure("))
  }

  test("division by zero is valid source and is not evaluated") {
    val output = captureOutput(Calculator.processExpr("3 / 0;"))
    assert(output.endsWith("The unparsed statements are:\n{\n  (3 / 0);\n}\n"))
    assert(!output.contains("ArithmeticException"))
  }

  test("syntax errors include a message, location, source, and caret") {
    val output = captureOutput(Calculator.processExpr("x = ;"))
    assert(output.contains("Parse error at line 1, column 5: "))
    assert(output.contains("expected"))
    assert(output.endsWith("x = ;\n    ^\n"))
    assert(!output.contains("The abstract syntax tree is:"))
  }

  test("errors report the location within multiline input") {
    val output = captureOutput(Calculator.processExpr("x = 1;\ny = ;"))
    assert(output.contains("Parse error at line 2, column 5: "))
    assert(output.endsWith("y = ;\n    ^\n"))
  }

  test("invalid input does not prevent processing the next program") {
    val output = captureOutput {
      Calculator.processExpr("x = ;")
      Calculator.processExpr("x = 9;")
    }
    assert(output.indexOf("Parse error") < output.indexOf("You entered: x = 9;"))
    assert(output.endsWith("The unparsed statements are:\n{\n  x = 9;\n}\n"))
  }

  test("command-line arguments use the same program output") {
    val output = captureOutput(Calculator.main(Array("x", "=", "5;")))
    assert(output.endsWith("The unparsed statements are:\n{\n  x = 5;\n}\n"))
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
    assert(output.startsWith("You entered: if (1) {\n  x = 5;\n}\n"))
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
    assert(output.endsWith("The unparsed statements are:\n{\n  x = 9;\n}\n"))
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
    assert(output.startsWith("You entered: x = 5;\ny = 7;\n"))
    assert(output.endsWith("{\n  x = 5;\n  y = 7;\n}\n"))
    assert(captureOutput(Calculator.runRepl(_ => throw new EndOfFileException())).isEmpty)
  }

end TestCalculator
