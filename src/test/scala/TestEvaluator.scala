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
    assert(run("x = 3 + 4 - 5; x;")._1.get == Num(2))
  }

  test("an empty program evaluates to void") {
    val (result, store) = run("")
    assert(result.get == Void)
    assert(store.isEmpty)
  }

  test("assignment evaluates to void and defines the variable") {
    val (result, store) = run("x = 5;")
    assert(result.get == Num(0))
    assert(store.toMap == Map("x" -> Num(5)))
  }

  test("successive assignments define every variable") {
    val (result, store) = run("x = 5 ; y = 7;")
    assert(result.get == Num(0))
    assert(store.toMap == Map("x" -> Num(5), "y" -> Num(7)))
  }

  test("assignment overwrites an existing variable") {
    val (_, store) = run("x = 5; x = x + 1;")
    assert(store.toMap == Map("x" -> Num(6)))
  }

  test("a variable evaluates to its stored value") {
    val store = Store.empty
    store("y2") = Num(4)
    store("y4") = Num(1)
    assert(run(store, "((1 + y2) - (3 * y4)) / 5;").get == Num(0))
    assert(run(store, "x = ((1 + y2) - (3 * y4)) / 5;").get == Num(0))
    assert(store("x") == Num(0))
  }

  test("a block evaluates to the value of its last statement") {
    val (result, store) = run("{ x = 7; x; }")
    assert(result.get == Num(7))
    assert(store.toMap == Map("x" -> Num(7)))
  }

  test("a block of expressions evaluates to its last value") {
    assert(run("{ 1; 2; }")._1.get == Num(2))
    assert(run("1; 2; 3;")._1.get == Num(3))
  }

  test("an empty block evaluates to void") {
    assert(run("{ }")._1.get == Num(0))
  }

  test("a block ending in an assignment evaluates to void") {
    val store = Store.empty
    store("r") = Num(1)
    store("x") = Num(2)
    store("y") = Num(3)
    assert(run(store, "{ r = r + x; y = y + 1 ; }").get == Num(0))
    assert(store.toMap == Map("r" -> Num(3), "x" -> Num(2), "y" -> Num(4)))
  }

  test("nested blocks share the same store") {
    val (result, store) = run("{ x = 1; { y = x + 1; } y; }")
    assert(result.get == Num(2))
    assert(store.toMap == Map("x" -> Num(1), "y" -> Num(2)))
  }

  test("the store carries over between inputs") {
    val store = Store.empty
    assert(run(store, "x = 2;").get == Num(0))
    assert(run(store, "x * 3;").get == Num(6))
  }

  test("an undefined variable fails with NoSuchFieldException") {
    val (result, store) = run("z;")
    assert(failsWith[NoSuchFieldException](result))
    assert(store.isEmpty)
  }

  test("assigning from an undefined variable fails and defines nothing") {
    val (result, store) = run("x = y + 1;")
    assert(failsWith[NoSuchFieldException](result))
    assert(store.isEmpty)
  }

  test("statements before a failure keep their effects") {
    val (result, store) = run("x = 1; z;")
    assert(failsWith[NoSuchFieldException](result))
    assert(store.toMap == Map("x" -> Num(1)))
  }

  test("division and modulus by zero fail with ArithmeticException") {
    assert(failsWith[ArithmeticException](run("3 / 0;")._1))
    assert(failsWith[ArithmeticException](run("3 % 0;")._1))
  }

  test("conditionals select a branch using zero or nonzero guards") {
    for (guard, expected) <- List((0, 3), (1, 2), (7, 2), (-1, 2)) do
      val (result, store) = run(s"if ($guard) { x = 2; } else { x = 3; }")
      assert(result.get == Void)
      assert(store.toMap == Map("x" -> Num(expected)))
  }

  test("a conditional returns the selected branch's value") {
    assert(run("if (1) { 5; } else { 6; }")._1.get == Num(5))
    assert(run("if (0) { 5; } else { 6; }")._1.get == Num(6))
  }

  test("a false conditional without else returns void and leaves memory unchanged") {
    val (result, store) = run("if (0) { x = 2; }")
    assert(result.get == Void)
    assert(store.isEmpty)
    assert(run("if (1) { 7; }")._1.get == Num(7))
  }

  test("conditionals read guards and update variables in the shared store") {
    val (result, store) = run("x = 2; if (x - 2) { x = 9; } else { x = x + 1; } x;")
    assert(result.get == Num(3))
    assert(store.toMap == Map("x" -> Num(3)))
  }

  test("unselected branches neither fail nor change memory") {
    val (thenResult, thenStore) = run("if (1) { 5; } else { x = 1; z; }")
    assert(thenResult.get == Num(5))
    assert(thenStore.isEmpty)
    val (elseResult, elseStore) = run("if (0) { x = 1; 1 / 0; } else { 6; }")
    assert(elseResult.get == Num(6))
    assert(elseStore.isEmpty)
  }

  test("else if chains select the first true branch or the final else") {
    for (first, second, expected) <- List((1, 1, 10), (0, -2, 20), (0, 0, 30)) do
      assert(run(s"if ($first) { 10; } else if ($second) { 20; } else { 30; }")._1.get == Num(expected))
    assert(run("if (1) { 10; } else if (z) { 20; }")._1.get == Num(10))
    assert(run("if (1) { if (0) { z; } else { 7; } } else { z; }")._1.get == Num(7))
    assert(run("if (0) { z; } else if (0) { z; } else { 8; }")._1.get == Num(8))
    assert(run("if (0) { z; } else if (0) { z; }")._1.get == Void)
  }

  test("a failing guard executes neither branch and stops the program") {
    val (result, store) = run("x = 1; if (z) { x = 2; } else { x = 3; } x = 4;")
    assert(failsWith[NoSuchFieldException](result))
    assert(store.toMap == Map("x" -> Num(1)))
    assert(failsWith[ArithmeticException](run("if (1 / 0) { 5; } else { 6; }")._1))
  }

  test("failures in selected branches preserve earlier effects and stop execution") {
    for guard <- List(0, 1) do
      val (result, store) = run(
        s"if ($guard) { x = 2; z; x = 9; } else { x = 3; z; x = 9; } x = 10;"
      )
      assert(failsWith[NoSuchFieldException](result))
      assert(store.toMap == Map("x" -> Num(if guard == 0 then 3 else 2)))
  }

end TestEvaluator
