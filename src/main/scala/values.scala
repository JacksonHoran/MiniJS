package edu.luc.cs.laufer.cs371.expressions

/** The semantic values that MiniJS programs produce at runtime. */
enum Value derives CanEqual:
  case Num(value: Int)
  /** A structure ("instance"). Its fields use the same mutable map type as memory,
    * so assigning an `Ins` shares it rather than copying it, as in JavaScript.
    */
  case Ins(fields: Store)

/** The mutable store ("memory") that maps variable names to their values.
  * The map itself is mutable, so assigning to a new name defines that variable.
  */
type Store = collection.mutable.Map[String, Value]

object Store:
  def empty: Store = collection.mutable.Map.empty
