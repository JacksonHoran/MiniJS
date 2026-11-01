package edu.luc.cs.laufer.cs371.expressions

import Expr.*

object ASTBuilder extends ExprParser[Expr]:

  override def onExpr: Expr ~ List[String ~ Expr] => Expr =
    case first ~ rest =>
      rest.foldLeft(first):
        case (l, "+" ~ r) => Plus(l, r)
        case (l, _ ~ r) => Minus(l, r)

  override def onTerm: Expr ~ List[String ~ Expr] => Expr =
    case first ~ rest =>
      rest.foldLeft(first):
        case (l, "*" ~ r) => Times(l, r)
        case (l, "/" ~ r) => Div(l, r)
        case (l, _ ~ r) => Mod(l, r)

  override def onNumber = Constant.apply compose (_.toInt)

  override def onPlusFactor = identity

  override def onMinusFactor = UMinus.apply

  override def onParenExpr = identity

end ASTBuilder
