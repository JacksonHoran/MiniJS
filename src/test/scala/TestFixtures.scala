package edu.luc.cs.laufer.cs371.expressions

object TestFixtures:

  import scala.collection.immutable.ListMap
  import Expr.*

  val complex1 =
    Div(
      Minus(
        Plus(
          Constant(1),
          Constant(2)
        ),
        Times(
          Constant(3),
          Constant(4)
        )
      ),
      Constant(5)
    )

  val complex1string = "((1 + 2) - (3 * 4)) / 5"

  val complex1string2 = "  ((1 + 2) - (3 * 4)) / 5  "

  val complex2 =
    Mod(
      Minus(
        Plus(
          Constant(1),
          Constant(2)
        ),
        Times(
          UMinus(
            Constant(3)
          ),
          Constant(4)
        )
      ),
      Constant(5)
    )

  val complex2string = "((1 + 2) - (-3 * 4)) % 5"

  val bad = Div(Constant(3), Constant(0))

  val whileLoop =
    Loop(
      Variable("y"),
      Block(
        List(
          Assign(List("r"), Plus(Variable("r"), Variable("x"))),
          Assign(List("y"), Minus(Variable("y"), Constant(1)))
        )
      )
    )

  val whileLoopString = "while (y) { r = r + x; y = y - 1; }"

  val ifNoElse =
    Cond(
      Constant(1),
      Block(List(Assign(List("x"), Constant(2)))),
      Block(Nil)
    )

  val ifNoElseString = "if (1) { x = 2; }"

  private val complexVariables =
    Div(
      Minus(
        Plus(Constant(1), Variable("y2")),
        Times(Constant(3), Variable("y4"))
      ),
      Constant(5)
    )

  private val countUp =
    Block(
      List(
        Assign(List("r"), Plus(Variable("r"), Variable("x"))),
        Assign(List("y"), Plus(Variable("y"), Constant(1)))
      )
    )

  private def setX(value: Int) = Block(List(Assign(List("x"), Constant(value))))

  /** Valid programs paired with the AST that `ASTBuilder.repl` produces. */
  val validPrograms: List[(String, Expr)] = List(
    "" -> Nil,
    "x = 5;" -> List(Assign(List("x"), Constant(5))),
    "x = 5 ; y = 7;" -> List(Assign(List("x"), Constant(5)), Assign(List("y"), Constant(7))),
    "((1 + y2) - (3 * y4)) / 5;" -> List(complexVariables),
    "x = ((1 + y2) - (3 * y4)) / 5;" -> List(Assign(List("x"), complexVariables)),
    ifNoElseString -> List(ifNoElse),
    "if (1) { x = 2; } else { x = 3; }" ->
      List(Cond(Constant(1), Block(List(Assign(List("x"), Constant(2)))), Block(List(Assign(List("x"), Constant(3)))))),
    "{ r = r + x; y = y + 1 ; }" -> List(countUp),
    "if (4) { r = r + x; y = y + 1; }" -> List(Cond(Constant(4), countUp, Block(Nil))),
    whileLoopString -> List(whileLoop),
    "while (y) { r = r + x ; y = y - 1 ;}" -> List(whileLoop),
    "x = 3 + 4 - 5;" -> List(Assign(List("x"), Minus(Plus(Constant(3), Constant(4)), Constant(5)))),
    s"$complex1string;" -> List(complex1),
    s"$complex2string;" -> List(complex2),
    "3 / 0;" -> List(bad),
    "if(-3+4+5*6){while(0){x=3;y=5;{xy=88;}}}" ->
      List(
        Cond(
          Plus(Plus(UMinus(Constant(3)), Constant(4)), Times(Constant(5), Constant(6))),
          Block(
            List(
              Loop(
                Constant(0),
                Block(
                  List(
                    Assign(List("x"), Constant(3)),
                    Assign(List("y"), Constant(5)),
                    Block(List(Assign(List("xy"), Constant(88))))
                  )
                )
              )
            )
          ),
          Block(Nil)
        )
      ),
    "x = 1;\ny = 2;\n" -> List(Assign(List("x"), Constant(1)), Assign(List("y"), Constant(2))),
    "{ }" -> List(Block(Nil)),
    "iffy = whiley + elsewhere;" -> List(Assign(List("iffy"), Plus(Variable("whiley"), Variable("elsewhere")))),
    "x_1 = 2;" -> List(Assign(List("x_1"), Constant(2))),
    "if (1) { x = 1; } else if (2) { x = 2; }" ->
      List(Cond(Constant(1), setX(1), Cond(Constant(2), setX(2), Block(Nil)))),
    "if (1) { x = 1; } else if (2) { x = 2; } else { x = 3; }" ->
      List(Cond(Constant(1), setX(1), Cond(Constant(2), setX(2), setX(3)))),
    "if (1) { x = 1; } else if (2) { x = 2; } else if (3) { x = 3; } else { x = 4; }" ->
      List(Cond(Constant(1), setX(1), Cond(Constant(2), setX(2), Cond(Constant(3), setX(3), setX(4))))),
    "x.a = 9;" -> List(Assign(List("x", "a"), Constant(9))),
    "x.c = 13;" -> List(Assign(List("x", "c"), Constant(13))),
    "list.tail.tail.head = 4;" -> List(Assign(List("list", "tail", "tail", "head"), Constant(4))),
    "r.course1.totalScore = x + 1;" ->
      List(Assign(List("r", "course1", "totalScore"), Plus(Variable("x"), Constant(1)))),
    "x . a = 9;" -> List(Assign(List("x", "a"), Constant(9))),
    "if (1) { x.iffy = 2; }" -> List(Cond(Constant(1), Block(List(Assign(List("x", "iffy"), Constant(2)))), Block(Nil)))
  ).map((source, statements) => source -> Block(statements))

  private def struct(fields: (String, Expr)*) = Struct(ListMap(fields*))

  private def select(root: String, fields: String*): Expr = fields.foldLeft(Variable(root): Expr)(Select.apply)

  val listStruct =
    struct("head" -> Constant(1), "tail" -> struct("head" -> Constant(2), "tail" -> struct("head" -> Constant(3), "tail" -> Constant(0))))

  /** Valid programs with structures, paired with the AST that `ASTBuilder.repl` produces.
    * Kept apart from `validPrograms` until the unparser supports structures.
    */
  val structurePrograms: List[(String, Expr)] = List(
    "x = { a: 3 + 4, b: 5 + 6 };" ->
      List(Assign(List("x"), struct("a" -> Plus(Constant(3), Constant(4)), "b" -> Plus(Constant(5), Constant(6))))),
    "list = { head: 1, tail: { head: 2, tail: { head: 3, tail: 0 } } };" -> List(Assign(List("list"), listStruct)),
    "x.a;" -> List(select("x", "a")),
    "list.tail.tail.head;" -> List(select("list", "tail", "tail", "head")),
    "x = {};" -> List(Assign(List("x"), struct())),
    "x = { };" -> List(Assign(List("x"), struct())),
    "{}" -> List(Block(Nil)),
    "{ a: 1 };" -> List(struct("a" -> Constant(1))),
    "x = { a: {}, b: y.c };" -> List(Assign(List("x"), struct("a" -> struct(), "b" -> select("y", "c")))),
    "x = { a: 1, a: 2 };" -> List(Assign(List("x"), struct("a" -> Constant(2)))),
    "-x.a * 2;" -> List(Times(UMinus(select("x", "a")), Constant(2))),
    "x . a;" -> List(select("x", "a")),
    "r.course1.totalScore = r.course1.firstExamScore + r.course1.secondExamScore;" ->
      List(
        Assign(
          List("r", "course1", "totalScore"),
          Plus(select("r", "course1", "firstExamScore"), select("r", "course1", "secondExamScore"))
        )
      ),
    "r.course2 = r.course1;" -> List(Assign(List("r", "course2"), select("r", "course1"))),
    "while (curr) { sum = sum + curr.head ; curr = curr.tail ; }" ->
      List(
        Loop(
          Variable("curr"),
          Block(
            List(
              Assign(List("sum"), Plus(Variable("sum"), select("curr", "head"))),
              Assign(List("curr"), select("curr", "tail"))
            )
          )
        )
      )
  ).map((source, statements) => source -> Block(statements))

  /** Programs that `ASTBuilder.repl` must reject. */
  val invalidPrograms: List[String] = List(
    "x = ;",
    "x = 5",
    "5",
    "3 + ;",
    "x = 5 y = 7;",
    "x == 1;",
    "1x = 2;",
    "_x = 1;",
    "if = 3;",
    "x = while;",
    "if (1) x = 2;",
    "if 1 { x = 2; }",
    "if () { x = 2; }",
    "if (1) { x = 2; } else x = 3;",
    "else { x = 3; }",
    "while () { }",
    "while (y) r = r + x;",
    "while (y) { r = r + x;",
    "{ x = 1;",
    "x = 1; }",
    "((1 + y2) - (3 * y4) / 5;",
    "x = 99999999999;",
    "if (1) { x = 1; } else if { x = 2; }",
    "if (1) { x = 1; } else if (2) x = 2;",
    "if (1) { x = 1; } else { x = 2; } else { x = 3; }",
    "if (1) { x = 1; } elseif (2) { x = 2; }",
    "x. = 1;",
    "x.1 = 2;",
    ".a = 1;",
    "x..a = 1;",
    "x.a. = 1;",
    "x.if = 1;",
    "x.a = ;",
    "x.a = 1",
    "x = { a };",
    "x = { a: 1, };",
    "x = { , };",
    "x = { 1: 2 };",
    "x = { if: 1 };",
    "x = { a: 1 b: 2 };",
    "x = { a = 1 };",
    "x = { a: 1 ;",
    "x = { a: x = 1 };",
    "x.;",
    "x.a.;",
    "x = 1.a;",
    "{};"
  )

end TestFixtures
