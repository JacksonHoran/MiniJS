package edu.luc.cs.laufer.cs371.expressions

import scala.util.parsing.combinator.JavaTokenParsers
import Expr.*

trait ExprParser[Result] extends JavaTokenParsers:

  /**
   * Enable missing typesafe equality for `~`.
   * TODO remove once the combinator parser library provides this.
   */
  given [A, B](using CanEqual[A, A], CanEqual[B, B]): CanEqual[A ~ B, A ~ B] = CanEqual.derived

  /** repl ::= statement* */
  def repl: Parser[Result] = rep(statement) ^^ onBlock

  /** statement ::= assignment | conditional | loop | block | expr ";" */
  def statement: Parser[Result] =
    assignment
    | conditional
    | loop
    | block
    | expr <~ ";"

  /** assignment ::= ident { "." ident }* "=" expr ";" */
  def assignment: Parser[Result] = ident ~ rep("." ~> ident) ~ ("=" ~> expr <~ ";") ^^ onAssign

  /** conditional ::= "if" "(" expr ")" block [ "else" ( conditional | block ) ] */
  def conditional: Parser[Result] =
    keyword("if") ~> ("(" ~> expr <~ ")") ~ block ~ opt(keyword("else") ~> (conditional | block)) ^^ onConditional

  /** loop ::= "while" "(" expr ")" block */
  def loop: Parser[Result] = keyword("while") ~> ("(" ~> expr <~ ")") ~ block ^^ onLoop

  /** block ::= "{" statement* "}" */
  def block: Parser[Result] = "{" ~> rep(statement) <~ "}" ^^ onBlock

  /** expr ::= term { { "+" | "-" } term }* */
  def expr: Parser[Result] = term ~! rep(("+" | "-") ~ term) ^^ onExpr

  /** term ::= factor { { "*" | "/" | "%" } factor }* */
  def term: Parser[Result] = factor ~! rep(("*" | "/" | "%") ~ factor) ^^ onTerm

  /** factor ::= ident { "." ident }* | number | "+" factor | "-" factor | "(" expr ")" | struct */
  def factor: Parser[Result] =
    number ^^ onNumber
    | (ident ^^ onVariable) ~ rep("." ~> ident) ^^ onSelect
    | "+" ~> factor ^^ onPlusFactor
    | "-" ~> factor ^^ onMinusFactor
    | "(" ~> expr <~ ")" ^^ onParenExpr
    | struct

  /** struct ::= "{" "}" | "{" field { "," field }* "}" */
  def struct: Parser[Result] = "{" ~> repsep(field, ",") <~ "}" ^^ onStruct

  /** field ::= ident ":" expr */
  def field: Parser[String ~ Result] = ident ~ (":" ~> expr)

  /** number ::= [0-9]+ (must fit in an Int) */
  def number: Parser[String] =
    regex("""\d+""".r) ^? ({ case s if s.toIntOption.isDefined => s }, s => s"integer out of range: $s")

  /** ident ::= [a-zA-Z] [a-zA-Z0-9_]* (except reserved words) */
  override def ident: Parser[String] =
    regex("""[a-zA-Z][a-zA-Z0-9_]*""".r) ^? (
      { case s if !Set("if", "else", "while").contains(s) => s },
      s => s"reserved word: $s"
    )

  /** Matches a whole word, so `if` does not match the start of `iffy`. */
  private def keyword(word: String): Parser[String] = regex(s"$word\\b".r)

  def onBlock: List[Result] => Result
  def onAssign: String ~ List[String] ~ Result => Result
  def onConditional: Result ~ Result ~ Option[Result] => Result
  def onLoop: Result ~ Result => Result
  def onExpr: Result ~ List[String ~ Result] => Result
  def onTerm: Result ~ List[String ~ Result] => Result
  def onNumber: String => Result
  def onVariable: String => Result
  def onSelect: Result ~ List[String] => Result
  def onStruct: List[String ~ Result] => Result
  def onPlusFactor: Result => Result
  def onMinusFactor: Result => Result
  def onParenExpr: Result => Result
  
end ExprParser
