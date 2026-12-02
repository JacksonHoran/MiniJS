package edu.luc.cs.laufer.cs371.expressions

import scala.collection.immutable.ListMap
import Expr.*

object ASTBuilder extends ExprParser[Expr]:

  override def onBlock = Block.apply

  override def onAssign: String ~ List[String] ~ Expr => Expr =
    case root ~ fields ~ value => Assign(root :: fields, value)

  override def onConditional: Expr ~ Expr ~ Option[Expr] => Expr =
    case guard ~ thenBranch ~ elseBranch => Cond(guard, thenBranch, elseBranch.getOrElse(Block(Nil)))

  override def onLoop: Expr ~ Expr => Expr =
    case guard ~ body => Loop(guard, body)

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

  override def onVariable = Variable.apply

  override def onSelect: Expr ~ List[String] => Expr =
    case root ~ fields => fields.foldLeft(root)(Select.apply)

  /** A repeated field name keeps its last value, as in JavaScript. */
  override def onStruct: List[String ~ Expr] => Expr =
    fields => Struct(ListMap.from(fields.map { case name ~ value => name -> value }))

  override def onPlusFactor = identity

  override def onMinusFactor = UMinus.apply

  override def onParenExpr = identity

end ASTBuilder
