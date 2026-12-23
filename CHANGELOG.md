# Changelog

## 1.8.2 (2026-12-23)

### Fixed

- `TlsVerifyNone` reports the bare atom `verify_none` in an option list, such as `[verify_none | Opts]`, which
  libraries like `fast_tls` accept. Before, only `{verify, verify_none}` tuples and map entries were reported,
  so 2 occurrences in ejabberd were missed.
- `WeakHashAlgorithm` reports HMAC calls with a weak hash: `crypto:mac/4` and `crypto:macN/5` with `md4`,
  `md5` or `sha`. Before, only `erlang:md5`, `crypto:hash` and `crypto:hash_init` were checked, so 2
  HMAC-SHA1 calls in ejabberd were missed.
- `HardcodedPassword` does not report credential pairs in helper functions whose name has a whole `hide`,
  `mask` or `redact` word, such as `hide_sensitive_args`, where values like `<<"hidden_by_ejabberd">>` are
  placeholders for log output rather than secrets.
- `TlsVerifyNone` does not report test modules (`*_SUITE.erl`, `*_tests.erl`) or files under a `test`
  directory. This removes 3 findings in the Cowboy test helper.

## 1.8.1 (2026-12-23)

### Fixed

- The parser accepts three macro forms that made a file fail to parse: a macro call with a binary segment
  as an argument (`?SIMPLE_PARSE_TABLE($T, Value:64/unsigned, timestamp);`), an attribute that comes whole
  from a macro (`-?protocol_type(amqp_field_type()).`), and an `-export` whose function list is a macro
  (`-export(?STATEFUL_CALLBACKS).`). Before, `ParsingError` reported such a file, and the other rules and
  metrics skipped it; this affected 3 of the 865 RabbitMQ files that were scanned. The functions of an
  export list that comes from a macro are not known, so `ExportOneFunctionPerLine` and the public API
  metrics skip such a list.
- `SpaceAfterBeforeOperators` checks the `/` division operator again, but only where `/` really divides:
  inside a function or a `-if`/`-elif` condition, where it parses as a multiplication. It still ignores
  arities (`fun foo/1`), binary segment types (`Value:8/binary`, `Rest/binary`, `X/signed-integer`) and
  function names in attributes (`-export_type([t/0])`, `-compile({inline, [f/1]})`). A slash that is not
  the first operator of the segment value or whose right side cannot be a type name, as in
  `<<A*B/binary>>` or `<<A/B>>`, is still reported as division. In 1.8.0 `/` was not checked at all, so a
  division without spaces such as `A/B` was not reported.

## 1.8.0 (2026-12-21)

### Changed

- Header files (`.hrl`) are analyzed by default: the default of `sonar.erlang.file.suffixes` is now
  `.erl,.hrl` instead of `.erl`. Before, rules and metrics never saw the macros, records, types and
  functions defined in header files, although most projects list them in `sonar.inclusions`. The number of
  issues and lines of code goes up after upgrading, and a quality gate may fail. To analyze `.erl` files
  only, as before, set `sonar.erlang.file.suffixes=.erl` in the project or in the global settings.

### Fixed

- `LineLength` measures each line of a multiline string or comment on its own. Before, the opening line of
  a triple-quoted `-doc` or `-moduledoc` string was reported even when it was short, and a long line inside
  such a string was not reported where it is.
- `FunctionDefAndClausesSeparation` no longer requires a blank line between an attribute and the function
  that follows it. Before, a function directly after `-define`, `-ifdef`, `-include_lib`, `-compile`,
  `-endif`, `-record`, `-type`, `-dialyzer`, `-undef` or `-else` was reported when it had no blank line
  above it. Attributes such as `-spec` and `-callback` are not part of the spacing check at all, so
  both `-spec f().` directly above `f()` and a blank line between them are fine; exactly one blank line
  is still required between two function definitions.
- `SpaceAfterBeforeOperators` no longer reports operators that are not binary operators, are on another
  line, or are surrounded by more than one space for alignment. Before, it reported `/` in arity
  (`fun foo/1`) and in binary segment types (`Value:8/binary`), which are written without spaces; a
  unary `-` or `+` (`-1`, `+1`) that by definition takes no space; an operator at the end of a line
  whose other operand is on the next line; a pattern match whose left side is a macro
  (`?IS_MQTT_V5 = Channel`) or a record spanning several lines; and aligned code such as
  `Scheme   = maps:get(...)`. The message column now points at the operator itself. The rule no longer
  checks `/` at all, because it cannot tell division from arity and binary segment types, so a
  division without spaces such as `A/B` is not reported either.
- `ReceiveWithoutAfter` no longer reports a receive that handles `{'DOWN', MRef, process, ...}`. A
  monitor guarantees the DOWN message, so such a receive cannot wait forever: the wait is bounded by the
  monitored process's exit.

## 1.7.1 (2026-12-18)

The plugin is now maintained independently at https://github.com/mikewoo/sonar-erlang. Rules, quality
profiles and report import are the same as in 1.7.0.

### Changed

- The organization, homepage, source and issue tracker links that SonarQube shows for the plugin point to
  this repository instead of Evolution and evolution-gaming/sonar-erlang

### Added

- The full texts of the GNU LGPL v3 (`COPYING.LESSER`) and GNU GPL v3 (`COPYING`), in the repository and
  in `META-INF` of the plugin jar

## 1.7.0 (2026-12-17)

### Added

- Parser support for Erlang/OTP 25–29 syntax: `maybe` expressions, digit separators, triple-quoted strings
  and sigils, `-if`/`-elif`, expressions in custom attributes, zip and strict generators, EEP-78
  comprehensions, EEP-79 native records and `-nominal`, plus macro idioms used in EMQX such as `#?TAB.field`
- 18 security rules with CWE and OWASP Top 10 metadata, reported as vulnerabilities or security hotspots:
  `AtomExhaustion`, `DynamicCodeExecution`, `HardcodedCookie`, `HardcodedPassword`, `InsecureRandom`,
  `MissingFormatStatus`, `OsCommandExecution`, `PathTraversal`, `PublicNamedEtsTable`, `RegexInjection`,
  `SshDaemon`, `TimingUnsafeCompare`, `TlsVerifyNone`, `UnsafeBinaryToTerm`, `WeakCipherAlgorithm`,
  `WeakHashAlgorithm`, `WeakTlsVersion` and `XmerlXxe`
- 3 pitfall and obsolete-syntax rules: `InfiniteTimeoutCall`, `ReceiveWithoutAfter` and `ObsoleteMaybeFeature`

### Changed

- The built-in `Sonar way` profile has 116 rules instead of 100:
  - Added: the 18 security rules, the 3 pitfall and obsolete-syntax rules, `ParsingError` and
    `NoSpaceAfterBeforeBrackets`
  - Removed: `IndentionSize`, `BlockSeparatorCharacter`, `ExportOneFunctionPerLine`,
    `FunctionDefAndClausesSeparation`, `SpaceAfterBeforeOperators`, `IsTailRecursive` and `MethodHasSpecs`.
    These rules are still available and can be activated in a custom quality profile.
- `DoNotUseEmptyFlowControl` also checks `-if` and `-elif` blocks

### Fixed

- `IndentionSize`, `MultipleBlankLines` and `NoEmacsStyleLeadingCommas` no longer report false positives
  inside or right after multiline string literals
- `IsTailRecursive`, `MethodHasSpecs`, `BranchesOfRecursion` and the AST scanner no longer fail on header
  files and other files without `-module`
- Cover data import no longer leaks native memory when it reads compressed terms
- The Xref importer reads the output of current `rebar3 xref`, where each warning starts with a
  `file:line: ` prefix (optionally after `===> `, or with a path but no line). Before, these lines were
  skipped, so no Xref issues were imported. Issues are now placed on the reported line when it starts a
  clause of the reported function, and on the file otherwise. Warnings whose path is not a project file
  (another app, a dependency under `_build/`) are skipped. Lines in the old format without a prefix are
  still imported as before, on the file found from the module name.
- Xref issue messages start at `Warning:` and no longer include the file and line prefix
- The Elvis importer recognises the rule names of current elvis_core releases: `max_line_length`,
  `operator_spaces`, `no_deep_nesting`, `no_god_modules`, `no_invalid_dynamic_calls`,
  `no_used_ignored_variables` (and `used_ignored_variable`), `macro_naming_convention` (and `macro_names`).
  Before, findings reported under these names were skipped.
- Elvis findings without a usable line, such as module-level findings that Elvis reports on line -1
  (`no_god_modules`) or a line past the end of the file, are reported on the file. Before, such a row made
  the Elvis sensor fail.
- Elvis rows are matched to project files by path, so files that share a name (for example in umbrella
  apps) no longer make the Elvis sensor fail. A bare file name that matches several files is skipped.

### Upgrade notes

- Projects that use the built-in `Sonar way` profile will see new security hotspots and issues after the
  upgrade. Issues of the rules removed from the profile are closed at the next analysis. To keep one of
  those rules, activate it in a custom quality profile that extends `Sonar way`.
- Projects that use the Xref report will see more Xref issues after upgrading, because lines that were
  skipped before are now imported
- For a function defined in a `.hrl` file, rebar3 reports the `.erl` path together with the line in the
  `.hrl` file. Such issues are placed on the `.erl` file without a line.
- Run Elvis from the project base directory: report paths are matched relative to it, so a report made
  inside an umbrella app (`apps/b`) can match a root file of the same relative path.
- `is undefined function` warnings name the called module; when that module is not part of the project,
  no issue is created (unchanged behaviour)
