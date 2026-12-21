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
package org.sonar.plugins.erlang.languages;

import org.junit.Test;
import org.sonar.api.config.PropertyDefinition;
import org.sonar.api.config.internal.MapSettings;
import org.sonar.plugins.erlang.settings.ErlangLanguageProperties;

import static org.assertj.core.api.Assertions.assertThat;

public class ErlangLanguageTest {

  @Test
  public void analyzes_erl_and_hrl_files_by_default() {
    ErlangLanguage language = new ErlangLanguage(new MapSettings().asConfig());
    assertThat(language.getFileSuffixes()).containsExactly(".erl", ".hrl");
  }

  @Test
  public void property_default_includes_header_files() {
    PropertyDefinition definition = ErlangLanguageProperties.getProperties().get(0);
    assertThat(definition.key()).isEqualTo(ErlangLanguageProperties.FILE_SUFFIXES_KEY);
    assertThat(definition.defaultValue()).isEqualTo(".erl,.hrl");
  }

  @Test
  public void suffixes_can_be_set_back_to_erl_only() {
    MapSettings settings = new MapSettings();
    settings.setProperty(ErlangLanguageProperties.FILE_SUFFIXES_KEY, ".erl");
    assertThat(new ErlangLanguage(settings.asConfig()).getFileSuffixes()).containsExactly(".erl");
  }

}
