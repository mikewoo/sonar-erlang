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
package org.sonar.erlang.checks.security;

import com.sonar.sslr.api.AstNode;
import org.sonar.check.BelongsToProfile;
import org.sonar.check.Priority;
import org.sonar.check.Rule;
import org.sonar.erlang.checks.CheckList;
import org.sonar.erlang.checks.RuleMetadata;
import org.sonar.erlang.parser.ErlangGrammarImpl;
import org.sonar.squidbridge.annotations.SqaleConstantRemediation;

/**
 * {verify, verify_none} tuples and map entries, and the bare atom verify_none in an option list (accepted
 * by fast_tls), disable the validation of the peer certificate (man-in-the-middle).
 */
@Rule(key = "TlsVerifyNone", priority = Priority.CRITICAL)
@BelongsToProfile(title = CheckList.REPOSITORY_NAME, priority = Priority.CRITICAL)
@SqaleConstantRemediation("15min")
@RuleMetadata(type = "VULNERABILITY", cwe = {295}, owaspTop10 = {"A2", "A7"})
public class TlsVerifyNoneCheck extends AbstractKeyValueCheck {

  private static final String MESSAGE = "Enable certificate validation: use {verify, verify_peer} with"
    + " {cacerts, public_key:cacerts_get()} or {cacertfile, File}.";

  @Override
  public void init() {
    super.init();
    subscribeTo(ErlangGrammarImpl.listLiteral);
  }

  @Override
  public void visitNode(AstNode node) {
    if (TestFiles.isTestFile(getContext().getFile())) {
      return;
    }
    if (node.is(ErlangGrammarImpl.listLiteral)) {
      visitList(node);
    } else {
      super.visitNode(node);
    }
  }

  private void visitList(AstNode list) {
    if (inPattern(list)) {
      return;
    }
    AstNode verifyNone = null;
    boolean verifyPeer = false;
    for (AstNode element : ErlangAst.listElements(list)) {
      String atom = ErlangAst.atomValue(element);
      if ("verify_none".equals(atom)) {
        verifyNone = element;
      } else if ("verify_peer".equals(atom)) {
        verifyPeer = true;
      }
    }
    // A list holding both atoms, such as hoconsc:enum([verify_peer, verify_none]), lists the allowed
    // values of a setting rather than the options of a connection.
    if (verifyNone != null && !verifyPeer) {
      report(verifyNone, MESSAGE);
    }
  }

  @Override
  protected void visitPair(AstNode pair, String key, AstNode value) {
    if ("verify".equals(key) && "verify_none".equals(ErlangAst.atomValue(value))) {
      report(pair, MESSAGE);
    }
  }

}