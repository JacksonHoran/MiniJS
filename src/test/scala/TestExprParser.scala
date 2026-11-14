package edu.luc.cs.laufer.cs371.expressions

import org.scalatest.funsuite.AnyFunSuite
import Expr.*
import TestFixtures.*

object MainCombinatorParser:
  def main(args: Array[String]): Unit =
    val parsedExpr = ASTBuilder.parseAll(ASTBuilder.expr, complex1string)
    println(parsedExpr.get)
    println(complex1)
    println(parsedExpr.get == complex1)
    println(util.Try(behaviors.evaluate(Store.empty)(parsedExpr.get)))
end MainCombinatorParser

class TestCombinatorParser extends AnyFunSuite:
  val parsedExpr = ASTBuilder.parseAll(ASTBuilder.expr, complex1string)
  val parsedExpr2 = ASTBuilder.parseAll(ASTBuilder.expr, complex1string2)
  test("parser works 1") { assert(parsedExpr.get == complex1) }
  test("parser works 2") { assert(parsedExpr2.get == complex1) }

  private def parse(s: String) = ASTBuilder.parseAll(ASTBuilder.expr, s)

  test("additive operators chain left to right") {
    assert(parse("3 + 4 - 5").get == Minus(Plus(Constant(3), Constant(4)), Constant(5)))
  }
  test("multiplicative operators chain left to right") {
    assert(parse("8 / 4 * 2 % 3").get == Mod(Times(Div(Constant(8), Constant(4)), Constant(2)), Constant(3)))
  }
  test("multiplication binds tighter than addition") {
    assert(parse("1 + 2 * 3").get == Plus(Constant(1), Times(Constant(2), Constant(3))))
  }
  test("negative numbers are unary minus") {
    assert(parse("-3").get == UMinus(Constant(3)))
    assert(parse("1 - -2").get == Minus(Constant(1), UMinus(Constant(2))))
  }
  test("incomplete expressions are rejected") {
    assert(parse("1 +").isEmpty)
    assert(parse("(1 + 2").isEmpty)
  }
  test("numbers too large for an Int are rejected") {
    assert(parse("99999999999").isEmpty)
  }
end TestCombinatorParser
