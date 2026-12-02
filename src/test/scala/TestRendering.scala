package edu.luc.cs.laufer.cs371.expressions

import scala.collection.immutable.ListMap
import org.scalatest.funsuite.AnyFunSuite
import org.json4s.native.JsonMethods.{compact, render}
import Expr.*
import behaviors.*
import TestFixtures.*

class TestRendering extends AnyFunSuite:

  private val jsonExamples: List[(Expr, String)] = List(
    Constant(3) -> "3",
    Variable("x") -> """{"Variable":"x"}""",
    UMinus(Constant(3)) -> """{"UMinus":3}""",
    Plus(Constant(1), Constant(2)) -> """{"Plus":[1,2]}""",
    Minus(Constant(1), Constant(2)) -> """{"Minus":[1,2]}""",
    Times(Constant(1), Constant(2)) -> """{"Times":[1,2]}""",
    Div(Constant(1), Constant(2)) -> """{"Div":[1,2]}""",
    Mod(Constant(1), Constant(2)) -> """{"Mod":[1,2]}""",
    Assign(List("x"), Variable("y")) -> """{"Assign":{"left":["x"],"right":{"Variable":"y"}}}""",
    Assign(List("x", "a", "b"), Constant(1)) -> """{"Assign":{"left":["x","a","b"],"right":1}}""",
    Block(Nil) -> """{"Block":[]}""",
    Struct(ListMap.empty) -> """{"Struct":{}}""",
    Struct(ListMap("b" -> Constant(1), "a" -> Variable("y"))) -> """{"Struct":{"b":1,"a":{"Variable":"y"}}}""",
    Select(Select(Variable("x"), "a"), "b") -> """{"Select":{"target":{"Select":{"target":{"Variable":"x"},"field":"a"}},"field":"b"}}""",
    Block(List(Constant(1), Variable("x"))) -> """{"Block":[1,{"Variable":"x"}]}""",
    ifNoElse -> """{"Cond":{"guard":1,"thenBranch":{"Block":[{"Assign":{"left":["x"],"right":2}}]},"elseBranch":{"Block":[]}}}""",
    whileLoop -> """{"Loop":{"guard":{"Variable":"y"},"body":{"Block":[{"Assign":{"left":["r"],"right":{"Plus":[{"Variable":"r"},{"Variable":"x"}]}}},{"Assign":{"left":["y"],"right":{"Minus":[{"Variable":"y"},1]}}}]}}}"""
  )

  for (ast, expected) <- jsonExamples do
    test(s"JSON structure: $ast") {
      assert(compact(render(toJson(ast))) == expected)
    }

  test("JSON strings are escaped by the JSON library") {
    val ast = Variable("quote\"slash\\line\n")
    assert(compact(render(toJson(ast))) == """{"Variable":"quote\"slash\\line\n"}""")
  }

  // repl adds a Block around the input; unparse retains that Block's braces.
  // Parse the emitted block directly to compare the same AST level.
  for (source, expected) <- validPrograms do
    test(s"unparser round trip: $source") {
      assert(ASTBuilder.parseAll(ASTBuilder.block, unparse(expected)).get == expected)
      assert(ASTBuilder.parseAll(ASTBuilder.repl, unparse(expected)).get == Block(List(expected)))
    }

  test("nested statements use two spaces and one statement per line") {
    val source = "if(-3+4+5*6){while(0){x=3;y=5;{xy=88;}}}"
    val ast = ASTBuilder.parseAll(ASTBuilder.repl, source).get
    assert(unparse(ast) ==
      """{
        |  if (((-3 + 4) + (5 * 6))) {
        |    while (0) {
        |      x = 3;
        |      y = 5;
        |      {
        |        xy = 88;
        |      }
        |    }
        |  } else {
        |  }
        |}""".stripMargin)
  }

  test("else if chains retain their AST structure and formatting") {
    val source = "if (1) { x = 1; } else if (2) { x = 2; } else { x = 3; }"
    val ast = ASTBuilder.parseAll(ASTBuilder.repl, source).get
    assert(unparse(ast) ==
      """{
        |  if (1) {
        |    x = 1;
        |  } else if (2) {
        |    x = 2;
        |  } else {
        |    x = 3;
        |  }
        |}""".stripMargin)
  }

  test("arithmetic expressions preserve infix operators and grouping") {
    assert(unparse(complex1) == "(((1 + 2) - (3 * 4)) / 5)")
    assert(unparse(complex2) == "(((1 + 2) - (-3 * 4)) % 5)")
    for ast <- List(complex1, complex2, UMinus(UMinus(Constant(3))), UMinus(Plus(Constant(1), Constant(2)))) do
      assert(ASTBuilder.parseAll(ASTBuilder.expr, unparse(ast)).get == ast)
  }

  test("assignments to fields print their path with dots") {
    assert(unparse(Assign(List("list", "tail", "head"), Constant(4))) == "list.tail.head = 4;")
  }

  test("structures print inline with their fields in source order") {
    val source = "x = { b: 3 + 4, a: {}, c: { d: y.e } };"
    assert(unparse(ASTBuilder.parseAll(ASTBuilder.repl, source).get) ==
      """{
        |  x = { b: (3 + 4), a: {}, c: { d: y.e } };
        |}""".stripMargin)
  }

  test("field selections print with dots inside expressions") {
    val source = "while (curr) { sum = sum + curr.head ; curr = curr.tail ; }"
    assert(unparse(ASTBuilder.parseAll(ASTBuilder.repl, source).get) ==
      """{
        |  while (curr) {
        |    sum = (sum + curr.head);
        |    curr = curr.tail;
        |  }
        |}""".stripMargin)
  }

  test("a structure used as a statement is parenthesized so it does not parse as a block") {
    assert(unparse(ASTBuilder.parseAll(ASTBuilder.repl, "{ a: 1 };").get) == "{\n  ({ a: 1 });\n}")
    assert(unparse(ASTBuilder.parseAll(ASTBuilder.repl, "({});").get) == "{\n  ({});\n}")
  }

  test("empty blocks and expression statements have source syntax") {
    assert(unparse(Block(Nil)) == "{\n}")
    assert(unparse(Block(List(Plus(Constant(1), Constant(2)), Variable("x")))) == "{\n  (1 + 2);\n  x;\n}")
  }

end TestRendering
