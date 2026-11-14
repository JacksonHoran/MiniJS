package edu.luc.cs.laufer.cs371.expressions

import util.Try
import org.scalatest.funsuite.AnyFunSuite

import behaviors.*
import TestFixtures.*

object Main:
  def main(args: Array[String]): Unit =
    process("p", complex1)
    process("q", complex2)
    process("f", bad)

  def process(n: String, e: Expr): Unit =
    println(s"$n = $e")
    println(s"evaluate($n) = ${Try(evaluate(Store.empty)(e))}")
    println(s"size($n) = ${size(e)}")
    println(s"height($n) = ${height(e)}")

end Main

class Test extends AnyFunSuite:
  test("evaluate(p)") { assert(evaluate(Store.empty)(complex1) == Value.Num(-1)) }
  test("size(p)") { assert(size(complex1) == 9) }
  test("height(p)") { assert(height(complex1) == 4) }
  test("evaluate(q)") { assert(evaluate(Store.empty)(complex2) == Value.Num(0)) }
  test("size(q)") { assert(size(complex2) == 10) }
  test("height(q)") { assert(height(complex2) == 5) }
  test("evaluate(bad)") { assert(Try(evaluate(Store.empty)(bad)).isFailure) }
  test("size(whileLoop)") { assert(size(whileLoop) == 11) }
  test("height(whileLoop)") { assert(height(whileLoop) == 5) }
  test("size(ifNoElse)") { assert(size(ifNoElse) == 6) }
  test("height(ifNoElse)") { assert(height(ifNoElse) == 4) }
  test("statements cannot be evaluated yet") {
    assert(Try(evaluate(Store.empty)(whileLoop)).isFailure)
    assert(Try(evaluate(Store.empty)(ifNoElse)).isFailure)
    assert(Try(evaluate(Store.empty)(Expr.Variable("x"))).isFailure)
  }
end Test
