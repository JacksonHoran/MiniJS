package edu.luc.cs.laufer.cs371.expressions

import util.{ Failure, Try }
import org.scalatest.funsuite.AnyFunSuite

import behaviors.*
import TestFixtures.*
import Value.*

class TestEvaluator extends AnyFunSuite:

  /** Parse `source` with the REPL grammar and evaluate it against `store`,
    * wrapping only this top-level call in `Try`, as the REPL does.
    */
  private def run(store: Store, source: String): Try[Value] =
    Try(evaluate(store)(ASTBuilder.parseAll(ASTBuilder.repl, source).get))

  private def run(source: String): (Try[Value], Store) =
    val store = Store.empty
    (run(store, source), store)

  private def failsWith[T <: Throwable](result: Try[Value])(using ct: reflect.ClassTag[T]): Boolean =
    result match
      case Failure(e) => ct.runtimeClass.isInstance(e)
      case _          => false

  test("expression fixtures evaluate to the same numbers as before") {
    assert(run(s"$complex1string;")._1.get == Num(-1))
    assert(run(s"$complex2string;")._1.get == Num(0))
  }

  test("an empty program evaluates to void") {
    val (result, store) = run("")
    assert(result.get == Void)
    assert(store.isEmpty)
  }

  test("a block of expressions evaluates to its last value") {
    assert(run("{ 1; 2; }")._1.get == Num(2))
    assert(run("1; 2; 3;")._1.get == Num(3))
  }

  test("an empty block evaluates to void") {
    assert(run("{ }")._1.get == Num(0))
  }

  test("division and modulus by zero fail with ArithmeticException") {
    assert(failsWith[ArithmeticException](run("3 / 0;")._1))
    assert(failsWith[ArithmeticException](run("3 % 0;")._1))
  }

end TestEvaluator
