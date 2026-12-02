package edu.luc.cs.laufer.cs371.expressions

import org.scalatest.funsuite.AnyFunSuite
import TestFixtures.*

class TestStatementParser extends AnyFunSuite:

  private def parse(s: String) = ASTBuilder.parseAll(ASTBuilder.repl, s)

  for (source, expected) <- validPrograms ++ structurePrograms do
    test(s"parses: $source") { assert(parse(source).get == expected) }

  for source <- invalidPrograms do
    test(s"rejects: $source") { assert(parse(source).isEmpty) }

end TestStatementParser
