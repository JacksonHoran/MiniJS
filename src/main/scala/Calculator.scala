package edu.luc.cs.laufer.cs371.expressions

import org.jline.reader.{EndOfFileException, LineReaderBuilder, UserInterruptException}
import org.jline.terminal.TerminalBuilder
import scala.util.Using

object Calculator:

  def processExpr(input: String): Unit =
    println("You entered: " + input)
    ASTBuilder.parseAll(ASTBuilder.repl, input) match
      case ASTBuilder.Success(expr, _) =>
        import org.json4s.native.JsonMethods.{pretty, render}
        import behaviors.*
        println("The abstract syntax tree is: " + expr)
        println("It has size " + size(expr) + " and height " + height(expr))
        println("The JSON structure corresponding to the AST is:")
        println(pretty(render(toJson(expr))))
        println("The unparsed statements are:")
        println(unparse(expr))
      case failure: ASTBuilder.NoSuccess =>
        val position = failure.next.pos
        println(s"Parse error at line ${position.line}, column ${position.column}: ${failure.msg}")
        println(position.longString)

  def main(args: Array[String]): Unit =
    if args.length > 0 then
      processExpr(args mkString " ")
    else
      Using.resource(TerminalBuilder.builder().system(true).build().nn): terminal =>
        val reader = LineReaderBuilder.builder().terminal(terminal).build().nn
        var running = true
        while running do
          try
            processExpr(reader.readLine("minijs> ").nn)
          catch
            case _: UserInterruptException => () // Ctrl-C cancels the current input.
            case _: EndOfFileException => running = false // Ctrl-D exits.

end Calculator
