package edu.luc.cs.laufer.cs371.expressions

import Expr.*
import Value.*

object behaviors:

  /** The value of statements that produce nothing, such as assignments and loops. */
  val Void: Value = Num(0)

  /** Evaluate `e` against `store`, updating the store as a side effect.
    * Evaluation assumes success and throws on failure, so callers wrap the
    * top-level call in `Try`.
    */
  def evaluate(store: Store)(e: Expr): Value =
    def num(e: Expr): Int = evaluate(store)(e) match
      case Num(value) => value
      case Ins(_)     => throw IllegalArgumentException("arithmetic on a structure")
    // As in JavaScript, every structure is true, even an empty one.
    def truthy(e: Expr): Boolean = evaluate(store)(e) match
      case Num(value) => value != 0
      case Ins(_)     => true
    e match
      case Constant(c) => Num(c)
      case UMinus(r)   => Num(-num(r))
      case Plus(l, r)  => Num(num(l) + num(r))
      case Minus(l, r) => Num(num(l) - num(r))
      case Times(l, r) => Num(num(l) * num(r))
      case Div(l, r)   => Num(num(l) / num(r))
      case Mod(l, r)   => Num(num(l) % num(r))
      case Variable(n) => store.getOrElse(n, throw NoSuchFieldException(n))
      case Assign(Nil, _) =>
        throw IllegalArgumentException("assignment requires a target")
      case Assign(path, r) =>
        // Resolve the parent map before evaluating the RHS. Only the final
        // field may be new; missing or numeric intermediate values fail.
        val target = path.init.foldLeft(store): (fields, name) =>
          fields.getOrElse(name, throw NoSuchFieldException(name)) match
            case Ins(next) => next
            case Num(_)    => throw NoSuchFieldException(name)
        target(path.last) = evaluate(store)(r)
        Void
      case Block(ss) => ss.foldLeft(Void)((_, s) => evaluate(store)(s))
      case Cond(g, t, f) => evaluate(store)(if truthy(g) then t else f)
      case Loop(g, b) =>
        while truthy(g) do
          val _ = evaluate(store)(b)
        Void
      case Struct(fs) =>
        val fields = Store.empty
        for (name, value) <- fs do fields(name) = evaluate(store)(value)
        Ins(fields)
      // JavaScript gives `undefined` for a missing field, but MiniJS has no `undefined`.
      case Select(t, f) => evaluate(store)(t) match
        case Ins(fields) => fields.getOrElse(f, throw NoSuchFieldException(f))
        case Num(_)      => throw NoSuchFieldException(f)

  def size(e: Expr): Int = e match
    case Constant(c) => 1
    case Variable(n) => 1
    case UMinus(r)   => 1 + size(r)
    case Plus(l, r)  => 1 + size(l) + size(r) // 1 + Seq(l, r).map(size).sum
    case Minus(l, r) => 1 + size(l) + size(r)
    case Times(l, r) => 1 + size(l) + size(r)
    case Div(l, r)   => 1 + size(l) + size(r)
    case Mod(l, r)   => 1 + size(l) + size(r)
    case Assign(_, r)  => 1 + size(r)
    case Block(ss)     => 1 + ss.map(size).sum
    case Cond(g, t, f) => 1 + size(g) + size(t) + size(f)
    case Loop(g, b)    => 1 + size(g) + size(b)
    case Struct(fs)    => 1 + fs.values.map(size).sum
    case Select(t, _)  => 1 + size(t)

  def height(e: Expr): Int = e match
    case Constant(c) => 1
    case Variable(n) => 1
    case UMinus(r)   => 1 + height(r)
    case Plus(l, r)  => 1 + math.max(height(l), height(r))  // 1 + Seq(l, r).map(height).max
    case Minus(l, r) => 1 + math.max(height(l), height(r))
    case Times(l, r) => 1 + math.max(height(l), height(r))
    case Div(l, r)   => 1 + math.max(height(l), height(r))
    case Mod(l, r)   => 1 + math.max(height(l), height(r))
    case Assign(_, r)  => 1 + height(r)
    case Block(ss)     => 1 + ss.map(height).maxOption.getOrElse(0)
    case Cond(g, t, f) => 1 + Seq(g, t, f).map(height).max
    case Loop(g, b)    => 1 + math.max(height(g), height(b))
    case Struct(fs)    => 1 + fs.values.map(height).maxOption.getOrElse(0)
    case Select(t, _)  => 1 + height(t)

  import org.json4s.JsonAST.{JField, JObject, JValue}
  import org.json4s.JsonDSL.*
  def toJson(e: Expr): JValue = e match
    case Constant(c) => c
    case Variable(n) => "Variable" -> n
    case UMinus(r)   => "UMinus" -> toJson(r)
    case Plus(l, r)  => "Plus" -> List(toJson(l), toJson(r))
    case Minus(l, r) => "Minus" -> List(toJson(l), toJson(r))
    case Times(l, r) => "Times" -> List(toJson(l), toJson(r))
    case Div(l, r)   => "Div" -> List(toJson(l), toJson(r))
    case Mod(l, r)   => "Mod" -> List(toJson(l), toJson(r))
    case Assign(path, r) => "Assign" -> (("left" -> path) ~ ("right" -> toJson(r)))
    case Block(ss) => "Block" -> ss.map(toJson)
    case Cond(g, t, f) =>
      "Cond" -> (("guard" -> toJson(g)) ~ ("thenBranch" -> toJson(t)) ~ ("elseBranch" -> toJson(f)))
    case Loop(g, b) => "Loop" -> (("guard" -> toJson(g)) ~ ("body" -> toJson(b)))
    case Struct(fs) => "Struct" -> JObject(fs.toList.map((name, value) => JField(name, toJson(value))))
    case Select(t, f) => "Select" -> (("target" -> toJson(t)) ~ ("field" -> f))

  /** Render expressions as infix and statements with two-space indentation.
    * A Block keeps its braces, including the outer program block.
    */
  def unparse(e: Expr): String = e match
    case Assign(_, _) | Block(_) | Cond(_, _, _) | Loop(_, _) => unparseStatement(e, 0)
    case _ => unparseExpression(e)

  private def unparseExpression(e: Expr): String = e match
    case Constant(c) => c.toString
    case Variable(n) => n
    case UMinus(r) => s"-${unparseExpression(r)}"
    case Plus(l, r) => s"(${unparseExpression(l)} + ${unparseExpression(r)})"
    case Minus(l, r) => s"(${unparseExpression(l)} - ${unparseExpression(r)})"
    case Times(l, r) => s"(${unparseExpression(l)} * ${unparseExpression(r)})"
    case Div(l, r) => s"(${unparseExpression(l)} / ${unparseExpression(r)})"
    case Mod(l, r) => s"(${unparseExpression(l)} % ${unparseExpression(r)})"
    case Struct(fs) if fs.isEmpty => "{}"
    case Struct(fs) => fs.map((name, value) => s"$name: ${unparseExpression(value)}").mkString("{ ", ", ", " }")
    case Select(t, f) => s"${unparseExpression(t)}.$f"
    case _ => throw IllegalArgumentException("a statement cannot appear inside an expression")

  private def unparseStatement(e: Expr, depth: Int): String =
    val indent = "  " * depth
    e match
      case Assign(path, r) => s"$indent${path.mkString(".")} = ${unparseExpression(r)};"
      case Block(ss) =>
        val lines = ss.map(unparseStatement(_, depth + 1))
        (List(s"$indent{") ++ lines ++ List(s"$indent}")).mkString("\n")
      case Cond(g, t, f) =>
        val thenSource = unparseStatement(t, depth).stripPrefix(indent)
        val elseSource = unparseStatement(f, depth).stripPrefix(indent)
        s"${indent}if (${unparseExpression(g)}) $thenSource else $elseSource"
      case Loop(g, b) =>
        val body = unparseStatement(b, depth).stripPrefix(indent)
        s"${indent}while (${unparseExpression(g)}) $body"
      // A statement starting with `{` would parse as a block, so wrap a struct in parentheses, as JavaScript requires.
      case Struct(_) => s"$indent(${unparseExpression(e)});"
      case _ => s"$indent${unparseExpression(e)};"

end behaviors
