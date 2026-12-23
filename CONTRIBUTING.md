# Contributing

Thank you for your interest in the SonarQube Erlang Plugin. Bug reports, feature suggestions, documentation fixes and code contributions are welcome.

The plugin is maintained at [mikewoo/sonar-erlang](https://github.com/mikewoo/sonar-erlang). It continues
[evolution-gaming/sonar-erlang](https://github.com/evolution-gaming/sonar-erlang) from version 1.6.1, so please
open issues and pull requests in this repository.

## Reporting bugs and suggesting features

- Search the [existing issues](https://github.com/mikewoo/sonar-erlang/issues) before opening a new one.
- Open a new issue with one of the [issue forms](https://github.com/mikewoo/sonar-erlang/issues/new/choose): bug report or feature request.
- For a bug, include the plugin version, the SonarQube version and edition, and as much useful data as you can:
  the Erlang source or header that triggers the problem, the analysis settings, scanner logs or report files.
  For a rule problem, name the rule key, for example `SpaceAfterBeforeOperators`.
- Remove confidential data such as passwords, host names and tokens from code snippets and logs.
- Do not report security vulnerabilities in a public issue. Follow [SECURITY.md](SECURITY.md) instead.

## Development

The project is built with Maven 3 and JDK 11 or later. It has been built and tested with JDK 25 and Maven 3.9.

```shell script
mvn clean verify
```

This runs the unit tests, the license header check, packaging and the jar size check. Always use `clean`:
without it the jarjar step in `sslr-erlang-toolkit` can skip repackaging and the jar size check then fails.

The [Development](README.md#development) section of the README describes how to build the plugin jar
(`mvn clean package`), how to run it on a local SonarQube with Docker and how to mount reports.

### Project layout

- `erlang-squid` - Erlang AST, metrics and parser bridge used by the other modules
- `sslr-erlang-toolkit` - SSLR grammar and parser for Erlang
- `erlang-checks` - rule implementations, rule descriptions and their tests
- `sonar-erlang-plugin` - the plugin itself: sensors, rule definitions, quality profiles and the importers of EUnit, Common Test, Dialyzer, Xref and Elvis reports

### Adding or changing a rule

- Rule implementations extend the check classes in `erlang-checks/src/main/java/org/sonar/erlang/checks/` and are registered in `org.sonar.erlang.checks.CheckList`.
- The rule name goes in `erlang-checks/src/main/resources/org/sonar/l10n/erlang.properties`, and the HTML description shown on the rule page goes in `erlang-checks/src/main/resources/org/sonar/l10n/erlang/rules/erlang/<RuleKey>.html`.
- Security rules declare their type and standards with `@RuleMetadata`, for example `@RuleMetadata(type = "VULNERABILITY", cwe = {295}, owaspTop10 = {"A2", "A7"})`, and are listed in the tables of [README.md](README.md).
- Add a unit test in `erlang-checks/src/test/java/org/sonar/erlang/checks/`, with any sample Erlang file in `erlang-checks/src/test/resources/checks/`.

### Pull requests

- Branch from `main` and keep each pull request focused on one change.
- Check that `mvn clean verify` passes. Continuous integration runs the same command for every pull request, and the required `Build` check must pass before merging.
- Add tests for bug fixes and new behavior. When a change affects parsing or rule results, it helps to also run the plugin against a real Erlang project as described in the README.
- Update [CHANGELOG.md](CHANGELOG.md) under `Unreleased` for user-visible changes, and update the README when rules or settings change.
- New source files must carry the license header from [GNU-LGPL-v3.txt](GNU-LGPL-v3.txt). `mvn clean verify` checks it.
- Write commit messages and pull request text in English. Pull requests are squash merged with a linear history, so the pull request title becomes the commit message. Recent commits use a prefix such as `fix(checks):`, `fix(parser):`, `docs:` or `chore:`.

## License

The plugin is licensed under the GNU Lesser General Public License, version 3 or later (LGPL-3.0-or-later). See
[COPYING.LESSER](COPYING.LESSER) and [COPYING](COPYING). There is no contributor license agreement. By submitting a
pull request you agree that your contribution is licensed under the same terms.
