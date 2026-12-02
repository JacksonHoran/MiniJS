package edu.luc.cs.laufer.cs371.expressions

/** An initial algebra of arithmetic expressions and imperative statements. */
enum Expr derives CanEqual:
  case Constant(value: Int)
  case Variable(name: String)
  case UMinus(expr: Expr)
  case Plus(left: Expr, right: Expr)
  case Minus(left: Expr, right: Expr)
  case Times(left: Expr, right: Expr)
  case Div(left: Expr, right: Expr)
  case Mod(left: Expr, right: Expr)
  /** `left` is the root variable followed by zero or more field names, so `x.a.b = e;` is `Assign(List(x, a, b), e)`. */
  case Assign(left: List[String], right: Expr)
  case Block(statements: List[Expr])
  case Cond(guard: Expr, thenBranch: Expr, elseBranch: Expr)
  case Loop(guard: Expr, body: Expr)
