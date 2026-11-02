package edu.luc.cs.laufer.cs371.expressions

object TestFixtures:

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
          Assign("r", Plus(Variable("r"), Variable("x"))),
          Assign("y", Minus(Variable("y"), Constant(1)))
        )
      )
    )

  val whileLoopString = "while (y) { r = r + x; y = y - 1; }"

  val ifNoElse =
    Cond(
      Constant(1),
      Block(List(Assign("x", Constant(2)))),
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
        Assign("r", Plus(Variable("r"), Variable("x"))),
        Assign("y", Plus(Variable("y"), Constant(1)))
      )
    )

  private def setX(value: Int) = Block(List(Assign("x", Constant(value))))

  /** Valid programs paired with the AST that `ASTBuilder.repl` produces. */
  val validPrograms: List[(String, Expr)] = List(
    "" -> Nil,
    "x = 5;" -> List(Assign("x", Constant(5))),
    "x = 5 ; y = 7;" -> List(Assign("x", Constant(5)), Assign("y", Constant(7))),
    "((1 + y2) - (3 * y4)) / 5;" -> List(complexVariables),
    "x = ((1 + y2) - (3 * y4)) / 5;" -> List(Assign("x", complexVariables)),
    ifNoElseString -> List(ifNoElse),
    "if (1) { x = 2; } else { x = 3; }" ->
      List(Cond(Constant(1), Block(List(Assign("x", Constant(2)))), Block(List(Assign("x", Constant(3)))))),
    "{ r = r + x; y = y + 1 ; }" -> List(countUp),
    "if (4) { r = r + x; y = y + 1; }" -> List(Cond(Constant(4), countUp, Block(Nil))),
    whileLoopString -> List(whileLoop),
    "while (y) { r = r + x ; y = y - 1 ;}" -> List(whileLoop),
    "x = 3 + 4 - 5;" -> List(Assign("x", Minus(Plus(Constant(3), Constant(4)), Constant(5)))),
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
                    Assign("x", Constant(3)),
                    Assign("y", Constant(5)),
                    Block(List(Assign("xy", Constant(88))))
                  )
                )
              )
            )
          ),
          Block(Nil)
        )
      ),
    "x = 1;\ny = 2;\n" -> List(Assign("x", Constant(1)), Assign("y", Constant(2))),
    "{ }" -> List(Block(Nil)),
    "iffy = whiley + elsewhere;" -> List(Assign("iffy", Plus(Variable("whiley"), Variable("elsewhere")))),
    "x_1 = 2;" -> List(Assign("x_1", Constant(2))),
    "if (1) { x = 1; } else if (2) { x = 2; }" ->
      List(Cond(Constant(1), setX(1), Cond(Constant(2), setX(2), Block(Nil)))),
    "if (1) { x = 1; } else if (2) { x = 2; } else { x = 3; }" ->
      List(Cond(Constant(1), setX(1), Cond(Constant(2), setX(2), setX(3)))),
    "if (1) { x = 1; } else if (2) { x = 2; } else if (3) { x = 3; } else { x = 4; }" ->
      List(Cond(Constant(1), setX(1), Cond(Constant(2), setX(2), Cond(Constant(3), setX(3), setX(4)))))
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
    "if (1) { x = 1; } elseif (2) { x = 2; }"
  )

end TestFixtures
