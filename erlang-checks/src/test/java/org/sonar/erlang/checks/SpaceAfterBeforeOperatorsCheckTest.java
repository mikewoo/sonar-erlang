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


import org.sonar.squidbridge.checks.CheckMessagesVerifier;
import org.junit.Test;

import org.sonar.squidbridge.api.SourceFile;

import java.io.File;

public class SpaceAfterBeforeOperatorsCheckTest {

  @Test
  public void test() {
    SpaceAfterBeforeOperatorsCheck check = new SpaceAfterBeforeOperatorsCheck();

    SourceFile file = TestHelper.scanSingleFile(new File(
      "src/test/resources/checks/spaceafteroperator.erl"), check);
    CheckMessagesVerifier.verify(file.getCheckMessages())
      .next().atLine(4).withMessage("No space after operator in column: 10.")
      .next().atLine(5).withMessage("No space after operator in column: 11.")
      .next().atLine(6).withMessage("No space after operator in column: 6.")
      .next().atLine(7).withMessage("No space after operator in column: 9.")
      .next().atLine(9).withMessage("No space after operator in column: 14.")
      .next().atLine(12).withMessage("No space after operator in column: 6.")
      .next().atLine(14).withMessage("No space after operator in column: 7.").noMore();
  }

  @Test
  public void arity_binary_segment_and_unary_contexts_are_ignored() {
    SpaceAfterBeforeOperatorsCheck check = new SpaceAfterBeforeOperatorsCheck();

    SourceFile file = TestHelper.scanSingleFile(new File(
      "src/test/resources/checks/spaceafteroperator_contexts.erl"), check);
    CheckMessagesVerifier.verify(file.getCheckMessages())
      .next().atLine(17).withMessage("No space after operator in column: 6.").noMore();
  }

  @Test
  public void division_inside_functions_is_checked() {
    SpaceAfterBeforeOperatorsCheck check = new SpaceAfterBeforeOperatorsCheck();

    SourceFile file = TestHelper.scanSingleFile(new File(
      "src/test/resources/checks/spaceafteroperator_division.erl"), check);
    CheckMessagesVerifier.verify(file.getCheckMessages())
      .next().atLine(13).withMessage("No space after operator in column: 9.")
      .next().atLine(16).withMessage("No space after operator in column: 16.")
      .next().atLine(27).withMessage("No space after operator in column: 19.")
      .next().atLine(32).withMessage("No space after operator in column: 12.")
      .next().atLine(36).withMessage("No space after operator in column: 6.")
      .next().atLine(39).withMessage("No space after operator in column: 8.")
      .next().atLine(41).withMessage("No space after operator in column: 8.")
      .next().atLine(42).withMessage("No space after operator in column: 8.")
      .next().atLine(46).withMessage("No space after operator in column: 10.").noMore();
  }

  @Test
  public void macro_and_multi_line_matches_are_ignored() {
    SpaceAfterBeforeOperatorsCheck check = new SpaceAfterBeforeOperatorsCheck();

    SourceFile file = TestHelper.scanSingleFile(new File(
      "src/test/resources/checks/spaceafteroperator_match.erl"), check);
    CheckMessagesVerifier.verify(file.getCheckMessages())
      .noMore();
  }

}
