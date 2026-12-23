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
import com.google.common.collect.ImmutableSet;
import com.sonar.sslr.api.AstNode;
import com.sonar.sslr.api.AstNodeType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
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

  private static final Set<AstNodeType> ARITHMETIC_EXPRESSIONS = ImmutableSet.of(
    ErlangGrammarImpl.unaryExpression, ErlangGrammarImpl.otherArithmeticExpression,
    ErlangGrammarImpl.multiplicativeExpression, ErlangGrammarImpl.additiveExpression);
  private static final Pattern TYPE_SPECIFIER_TOKEN = Pattern.compile("[a-z][A-Za-z0-9_@]*");

  final List<ErlangGrammarImpl> operators = ImmutableList.of(ErlangGrammarImpl.matchop,
    ErlangGrammarImpl.star, ErlangGrammarImpl.div, ErlangGrammarImpl.plus, ErlangGrammarImpl.minus);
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
      if (parent != null && parent.is(ErlangGrammarImpl.unaryExpression)) {
        return true;
      }
    }
    if (operator.getType() == ErlangGrammarImpl.div) {
      return !isDivision(operator);
    }
    // The '-' that joins the atoms of a segment type, as in <<Y/signed-integer>>
    return operator.getType() == ErlangGrammarImpl.minus && isBinarySegmentType(operator);
  }

  /**
   * The slash token is division (A / B) only where it parses as a multiplication inside Erlang
   * code that runs: a function body or a -if/-elif condition. It is not division in an arity
   * (fun foo/1, whose node is funcArity), or in an attribute list that names functions
   * (-export_type([t/0]), -compile({inline, [f/1]}), -ignore_xref([f/1])).
   */
  private static boolean isDivision(AstNode operator) {
    AstNode parent = operator.getParent();
    if (parent == null || !parent.is(ErlangGrammarImpl.multiplicativeExpression)) {
      return false;
    }
    if (isBinarySegmentType(operator)) {
      return false;
    }
    return operator.hasAncestor(ErlangGrammarImpl.functionDeclaration)
      || operator.hasAncestor(ErlangGrammarImpl.ifAttr)
      || operator.hasAncestor(ErlangGrammarImpl.elifAttr);
  }

  /**
   * A whole binary segment can be written without a size, as Rest/binary or X/signed-integer. The
   * grammar reads it as an arithmetic expression directly under binaryElement, with the slash
   * introducing the type specifier. Such a slash is a type, not a division, only when the part
   * after the slash is the type name: atoms joined with '-'. A variable or number there,
   * as in <<A/B>>, cannot be a type, so the slash is a division after all; a preceding
   * operator, as in <<A*B/binary>>, makes it a division too. A division in parentheses
   * (A/B) is wrapped in another expression and stays a division.
   */
  private static boolean isBinarySegmentType(AstNode operator) {
    AstNode node = operator.getParent();
    while (node != null && ARITHMETIC_EXPRESSIONS.contains(typeOf(node.getParent()))) {
      node = node.getParent();
    }
    if (node == null) {
      return false;
    }
    AstNode expression = node.getParent();
    if (expression == null || !expression.is(ErlangGrammarImpl.expression)) {
      return false;
    }
    AstNode binaryElement = expression.getParent();
    return binaryElement != null && binaryElement.is(ErlangGrammarImpl.binaryElement)
      && isTypeSuffix(operator);
  }

  /**
   * The part structurally after the slash (or after the '-' that joins type atoms) is the type
   * name. Only sibling nodes on the right are inspected, so a slash inside the left operand,
   * as in (f(<<X/binary>>))/binary, is not mistaken for the segment's slash. A type name can be
   * several atoms joined with '-', as in X/unsigned-big-integer.
   */
  private static boolean isTypeSuffix(AstNode operator) {
    AstNode multiplicative = operator.getType() == ErlangGrammarImpl.div
      ? operator.getParent() : leadingMultiplicative(operator);
    if (multiplicative == null || !multiplicative.is(ErlangGrammarImpl.multiplicativeExpression)) {
      return false;
    }
    AstNode slash = operator.getType() == ErlangGrammarImpl.div
      ? operator : lastDirectChild(multiplicative, ErlangGrammarImpl.div);
    // The type slash is the first operator of the segment value: after it only the type name
    // follows. A preceding '*' or '/', as in <<A*B/binary>>, makes it a division, not a type.
    if (slash == null || multiplicative.getChildren().indexOf(slash) != 1) {
      return false;
    }
    List<AstNode> suffix = new ArrayList<>();
    appendChildrenAfter(multiplicative, slash, suffix);
    AstNode child = multiplicative;
    while (child.getParent() != null && child.getParent().is(ErlangGrammarImpl.additiveExpression)) {
      AstNode additive = child.getParent();
      appendChildrenAfter(additive, child, suffix);
      child = additive;
    }
    return !suffix.isEmpty() && suffix.stream().allMatch(SpaceAfterBeforeOperatorsCheck::containsTypeTokensOnly);
  }

  /**
   * The leading multiplication of the additive expression around a '-' between type atoms, as in
   * X/unsigned-big-integer. An additive node keeps the leading multiplicative and every
   * operator/operand pair as direct children, so the slash is in that leading multiplicative.
   */
  private static AstNode leadingMultiplicative(AstNode minus) {
    AstNode additive = minus.getParent();
    if (additive == null || !additive.is(ErlangGrammarImpl.additiveExpression)) {
      return null;
    }
    return additive.getFirstChild(ErlangGrammarImpl.multiplicativeExpression);
  }

  private static void appendChildrenAfter(AstNode parent, AstNode child, List<AstNode> suffix) {
    List<AstNode> children = parent.getChildren();
    for (int i = children.indexOf(child) + 1; i < children.size(); i++) {
      suffix.add(children.get(i));
    }
  }

  private static AstNode lastDirectChild(AstNode node, AstNodeType type) {
    List<AstNode> children = node.getChildren();
    for (int i = children.size() - 1; i >= 0; i--) {
      if (children.get(i).getType() == type) {
        return children.get(i);
      }
    }
    return null;
  }

  private static boolean containsTypeTokensOnly(AstNode node) {
    return node.getTokens().stream().allMatch(SpaceAfterBeforeOperatorsCheck::isTypeToken);
  }

  private static boolean isTypeToken(com.sonar.sslr.api.Token token) {
    return "-".equals(token.getValue()) || TYPE_SPECIFIER_TOKEN.matcher(token.getValue()).matches();
  }

  private static AstNodeType typeOf(@Nullable AstNode node) {
    return node == null ? null : node.getType();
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
