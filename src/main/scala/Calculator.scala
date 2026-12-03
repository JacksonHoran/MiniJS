package edu.luc.cs.laufer.cs371.expressions

import org.jline.reader.{EndOfFileException, LineReaderBuilder, UserInterruptException}
import org.jline.terminal.TerminalBuilder
import scala.util.{Try, Using}

object Calculator:

  // Render every level explicitly: converting only the outer store to Map
  // still exposes mutable HashMap names inside structures. Sort for stable output.
  private def formatStore(store: Store): String =
    store.toList.sortBy(_._1).map { (name, value) =>
      s"$name -> ${formatValue(value)}"
    }.mkString("Map(", ", ", ")")

  private def formatValue(value: Value): String = value match
    case Value.Num(n) => s"Num($n)"
    case Value.Ins(fields) => s"Ins(${formatStore(fields)})"

  def processExpr(input: String, store: Store = Store.empty): Unit =
    println("Memory: " + formatStore(store))
    processProgram(input, store)

  private def processProgram(input: String, store: Store): Unit =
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
        println("It evaluates to " + Try(evaluate(store)(expr)).map(formatValue))
      case failure: ASTBuilder.NoSuccess =>
        val position = failure.next.pos
        println(s"Parse error at line ${position.line}, column ${position.column}: ${failure.msg}")
        println(position.longString)
    println("Memory: " + formatStore(store))

  def main(args: Array[String]): Unit =
    if args.length > 0 then
      processExpr(args mkString " ")
    else
      Using.resource(TerminalBuilder.builder().system(true).build().nn): terminal =>
        val reader = LineReaderBuilder.builder().terminal(terminal).build().nn
        runRepl(prompt => reader.readLine(prompt).nn)

  private[expressions] def runRepl(readLine: String => String): Unit =
    val store = Store.empty
    var pending = Vector.empty[String]
    var running = true

    def submitPending(): Unit =
      if pending.nonEmpty then
        processProgram(pending.mkString("\n"), store)
        pending = Vector.empty

    while running do
      try
        if pending.isEmpty then println("Memory: " + formatStore(store))
        val prompt = if pending.isEmpty then "minijs> " else "...> "
        val line = readLine(prompt)
        if line.trim.isEmpty then submitPending()
        else pending = pending :+ line
      catch
        case _: UserInterruptException => pending = Vector.empty // Cancel the whole pending program.
        case _: EndOfFileException =>
          submitPending() // Preserve a final program when input ends without a blank line.
          running = false

end Calculator
