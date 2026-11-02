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

end TestFixtures
