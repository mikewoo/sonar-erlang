/*
 * SonarQube Erlang Plugin
 * Copyright © 2012-2018 Tamas Kende <kende.tamas@gmail.com>
 * Copyright © 2018 Denes Hegedus (Cursor Insight Ltd.) <hegedenes@cursorinsight.com>
 * Copyright © 2020 Andris Raugulis <moo@arthepsy.eu>
 * Copyright © 2021 Daniils Petrovs <dpetrovs@evolution.com>
 * Copyright © 2026 MingMing Gui <ahqsgmm@gmail.com>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package org.sonar.erlang.checks;

import com.google.common.collect.ImmutableList;
import com.sonar.sslr.api.AstNode;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

import org.sonar.check.Priority;
import org.sonar.check.Rule;
import org.sonar.erlang.parser.ErlangGrammarImpl;
import org.sonar.squidbridge.annotations.SqaleConstantRemediation;
import org.sonar.squidbridge.checks.SquidCheck;
import org.sonar.sslr.parser.LexerlessGrammar;

@Rule(key = "SpaceAfterBeforeOperators", priority = Priority.MAJOR)
@SqaleConstantRemediation("2min")
public class SpaceAfterBeforeOperatorsCheck extends SquidCheck<LexerlessGrammar> {

  // "/" is left out: the parser gives division (A / B), arity (foo/1) and binary segment
  // types (Value:8/binary) the same node type, and the last two are written without spaces.
  final List<ErlangGrammarImpl> operators = ImmutableList.of(ErlangGrammarImpl.matchop,
    ErlangGrammarImpl.star, ErlangGrammarImpl.plus, ErlangGrammarImpl.minus);
  final List<Integer> failedLines = new ArrayList<>();

  private int numOfViolations = 0;

  @Override
  public void init() {
    subscribeTo(ErlangGrammarImpl.primaryExpression);
  }

  @Override
  public void visitFile(@Nullable AstNode astNode) {
    numOfViolations = 0;
    failedLines.clear();
  }

  @Override
  public void visitNode(AstNode ast) {
    AstNode compTo;
    if (numOfViolations < 100 && !failedLines.contains(ast.getTokenLine())) {
      AstNode next = ast.getNextAstNode();
      AstNode previous = ast.getPreviousAstNode();
      if (next != null && operators.contains(next.getType()) && !isExcludedOperator(next)) {
        if (next.getTokenLine() != ast.getLastToken().getLine()) {
          return;
        }
        compTo = next;
        failedLines.add(check(ast, compTo, false));
      } else if (previous != null && operators.contains(previous.getType())
        && !isExcludedOperator(previous)) {
        if (previous.getTokenLine() != ast.getTokenLine()) {
          return;
        }
        compTo = previous;
        failedLines.add(check(ast, compTo, true));
      }
    }
  }

  /**
   * A - or + in front of an expression is a unary operator (-1, -A, +1) and
   * takes no spaces by definition.
   */
  private boolean isExcludedOperator(AstNode operator) {
    if (operator.getType() == ErlangGrammarImpl.minus || operator.getType() == ErlangGrammarImpl.plus) {
      AstNode parent = operator.getParent();
      return parent != null && parent.is(ErlangGrammarImpl.unaryExpression);
    }
    return false;
  }

  private int check(AstNode ast, AstNode compTo, boolean previous) {
    int opCol = compTo.getToken().getColumn();
    int opLength = compTo.getTokenValue().length();
    boolean missingSpace;
    if (previous) {
      // the operator directly precedes the operand: require one space after it
      int operandStart = ast.getToken().getColumn();
      missingSpace = operandStart == opCol + opLength;
    } else {
      // the operator directly follows the operand: require one space before it
      int operandEnd = ast.getLastToken().getColumn() + ast.getLastToken().getValue().length();
      missingSpace = opCol == operandEnd;
    }
    if (missingSpace) {
      getContext().createLineViolation(this, "No space after operator in column: {0}.",
        compTo.getTokenLine(), opCol + 1);
      numOfViolations++;
      if (numOfViolations == 100) {
        getContext().createLineViolation(this,
          "File has reached 100 'No space after operator' violation.",
          compTo.getTokenLine(), opCol + 1);
      }
      return compTo.getTokenLine();
    }
    return -1;
  }
}
