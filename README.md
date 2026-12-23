[![Build](https://img.shields.io/github/actions/workflow/status/mikewoo/sonar-erlang/build.yml?branch=main&label=build&logo=github)](https://github.com/mikewoo/sonar-erlang/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/mikewoo/sonar-erlang?label=release)](https://github.com/mikewoo/sonar-erlang/releases/latest)
[![SonarQube](https://img.shields.io/badge/SonarQube-26.9_%7C_9.9_LTS_tested-4E9BCD?logo=sonarqube&logoColor=white)](#run-an-analysis-with-other-analyzers)
[![Erlang/OTP](https://img.shields.io/badge/Erlang%2FOTP-25--29-A90533?logo=erlang&logoColor=white)](#description--features)
[![JDK](https://img.shields.io/badge/JDK-11%2B-437291?logo=openjdk&logoColor=white)](#development)
[![License](https://img.shields.io/badge/license-LGPL--3.0-blue)](COPYING.LESSER)

# About

SonarQube server Erlang language plugin.

This plugin is maintained independently at https://github.com/mikewoo/sonar-erlang. It continues
[evolution-gaming/sonar-erlang](https://github.com/evolution-gaming/sonar-erlang) from its version 1.6.1
and is not affiliated with or endorsed by Evolution. The authors of earlier versions are credited in the
copyright notices of the source files.

## Description / Features

The plugin enables analysis of Erlang within SonarQube:

- Parses Erlang/OTP 25–29 syntax, including `maybe` expressions and multiline (triple-quoted) strings
- Code smell, complexity and formatting rules
- Security rules with CWE and OWASP Top 10 metadata, reported as vulnerabilities or security hotspots
- Imports EUnit, Common Test coverage, Dialyzer, Xref and Elvis reports

Changes between versions are listed in [CHANGELOG.md](CHANGELOG.md).

### Default quality profile

The built-in `Sonar way` profile contains 116 rules. It focuses on findings that are worth reviewing:

- All security rules, plus the pitfall and obsolete-syntax rules below
- `ParsingError` and a few low-noise formatting rules
- Noisy formatting rules such as `IndentionSize`, and `IsTailRecursive` and `MethodHasSpecs`, are **not**
  in the default profile. Activate them in your own quality profile if you need them, or use a formatter
  such as erlfmt or Elvis for formatting.

### Security rules

| Rule key | Type | Detects | CWE |
|---|---|---|---|
| `AtomExhaustion` | Hotspot | `list_to_atom/1`, `binary_to_atom/1,2` on dynamic data (atom table exhaustion) | 400, 770 |
| `DynamicCodeExecution` | Hotspot | Runtime code evaluation or loading (`erl_eval`, `file:eval`, `code:load_binary`, ...) | 94, 95 |
| `HardcodedCookie` | Vulnerability | Distribution cookie hard-coded in source | 798, 321 |
| `HardcodedPassword` | Hotspot | Passwords, tokens and API keys written in source | 798, 259 |
| `InsecureRandom` | Hotspot | `random` and non-cryptographic `rand` functions | 330, 338 |
| `MissingFormatStatus` | Hotspot | `gen_server` / `gen_statem` holding secrets without `format_status/1` | 532 |
| `OsCommandExecution` | Hotspot | `os:cmd/1,2` and `open_port({spawn, ...})` with dynamic commands | 78, 88 |
| `PathTraversal` | Hotspot | `file` functions called with paths built from external data | 22 |
| `PublicNamedEtsTable` | Hotspot | ETS tables that are both `public` and `named_table` | 284, 362 |
| `RegexInjection` | Hotspot | `re` patterns built from external data (injection, ReDoS) | 1333, 625 |
| `SshDaemon` | Hotspot | `ssh:daemon/1,2,3` exposing a network service | 284, 306 |
| `TimingUnsafeCompare` | Hotspot | Secrets (HMAC, signatures, hashes) compared with `=:=` / `==` | 208 |
| `TlsVerifyNone` | Vulnerability | `{verify, verify_none}` and the `verify_none` option atom disabling certificate validation | 295 |
| `UnsafeBinaryToTerm` | Hotspot | `binary_to_term/1` on untrusted data | 502, 400 |
| `WeakCipherAlgorithm` | Vulnerability | DES, 3DES, Blowfish, RC2, RC4 and ECB mode | 327 |
| `WeakHashAlgorithm` | Hotspot | MD4, MD5 and SHA-1 | 327, 328 |
| `WeakTlsVersion` | Vulnerability | SSL 3.0, TLS 1.0/1.1 and DTLS 1.0 | 326, 327 |
| `XmerlXxe` | Hotspot | `xmerl_scan` with entity expansion or external DTDs (XXE) | 611, 776 |

### Pitfall and obsolete-syntax rules

| Rule key | Detects |
|---|---|
| `InfiniteTimeoutCall` | `gen_server:call/3`, `gen_statem:call/3`, `gen_event:call/4` with timeout `infinity` |
| `ReceiveWithoutAfter` | `receive` expressions without an `after` clause |
| `ObsoleteMaybeFeature` | `-feature(maybe_expr, enable).`, which is no longer needed since OTP 27 |

Each rule's full description, with code examples, is shown on its rule page in SonarQube.

## Usage

### Run an Analysis with the SonarQube Scanner (recommended method)

To run an analysis of your Erlang project, use the SonarQube Scanner.
A sample project is available on GitHub: https://github.com/SonarSource/sonar-scanning-examples/tree/master/sonarqube-scanner

### Run an Analysis with other Analyzers

Maven and Ant can also be used to launch analysis on Erlang projects.

The plugin has been tested with SonarQube Community Build `26.9` (26.9.0.129388), by scanning five
real-world Erlang code bases: EMQX (1,708 Erlang files, about 385,000 lines of code), RabbitMQ (865
files), CouchDB (504 files), ejabberd (356 files, about 124,000 lines of code) and Cowboy 2.23.0 (196
files). Version 1.8.2 parses all files of the five code bases. It also reports 2 `TlsVerifyNone` and 2
`WeakHashAlgorithm` findings in ejabberd that 1.8.1 misses, and does not report the `HardcodedPassword`
false positive on the log redaction helper of ejabberd. Version 1.8.0 fails to parse 3 RabbitMQ files,
which use a macro as an attribute name (`-?TYPE(t()).`), as the function list of `-export`
(`-export(?CALLBACKS).`), or with a binary segment as an argument (`?M(V:64/unsigned)`). Version 1.8.2
has also been smoke-tested with SonarQube Community Edition `9.9` LTS (9.9.6.92038): the plugin loads,
and the Xref and Elvis reports of the sample projects are imported with the same results as with 1.8.1.

### Configuration

All available keys are available in SonarQube  dashboard administration or in [ErlangPlugin.java](sonar-erlang-plugin/src/main/java/org/sonar/plugins/erlang/ErlangPlugin.java)

#### File suffixes

`sonar.erlang.file.suffixes` - sets the suffixes of the files analyzed as Erlang, `.erl,.hrl` by default. Versions before 1.8.0 analyze `.erl` files only; set `.erl` to keep that behaviour.

#### EUnit report import

`sonar.erlang.eunit.reportsfolder` - sets the Eunit reports folder, `.eunit` by default.

`sonar.erlang.eunit.coverdata.filename` - sets the Eunit coverage report file name, `eunit.coverdata` by default.

#### Common Test report import

`sonar.erlang.ct.coverdata.filename` - sets the Common Test coverage file name, `all.coverdata` by default in project root. The easiest way to export this file is to use a [cover spec file](https://erlang.org/doc/apps/common_test/cover_chapter.html#the-cover-specification-file).

You can see an example of such a file [HERE](sonar-erlang-plugin/src/test/resources/org/sonar/plugins/erlang/erlcount/config/test.cover.spec).

Check out how to configure Common Test for coverage in the [sample Makefile](sonar-erlang-plugin/src/test/resources/org/sonar/plugins/erlang/erlcount/Makefile).

#### Dialyzer

`sonar.erlang.dialyzer.filename` - sets Dialyzer report file name.

[See issue about Dialyzer](https://github.com/evolution-gaming/sonar-erlang/issues/24)

#### Xref

`sonar.erlang.xref.filename` - sets Xref report file name, located in Eunit report folder. `xref.log` by default.

Both the output of current `rebar3 xref`, where each warning has a `file:line: ` prefix (for example `src/foo.erl:12: Warning: ...`), and the older format without a prefix are supported. With a prefix, the issue is placed on the reported line when that line starts a clause of the reported function, and on the file otherwise. This covers functions defined in a `.hrl` file, which rebar3 reports with the `.erl` path and the line in the `.hrl` file. Warnings whose path is not a file of the project, such as another app or a dependency under `_build/`, are skipped. Without a prefix, the issue is placed on the file found from the module name. Versions before 1.7.0 skip prefixed lines and import no issues from such a report.

#### Elvis

`sonar.erlang.elvis.filename` - sets [Elvis](https://github.com/inaka/elvis) report file name.

The report must be in Elvis's parsable format (`file:line:rule:message`). With rebar3_lint, set `{elvis, [{output_format, parsable}]}` in `rebar.config`; the default `plain` and `colors` formats are not recognised. Both the old and the current elvis_core rule names are recognised (for example `line_length` and `max_line_length`, `operator_space` and `operator_spaces`). Module-level findings, which Elvis reports on line -1 (such as `no_god_modules`), are placed on the file. Run Elvis from the project base directory: report paths are matched relative to it, so in an umbrella project a path such as `src/foo.erl` reported from inside `apps/b` would be matched to the root `src/foo.erl` if one exists. Known limitation: findings of Elvis rules that have no matching rule in this plugin, such as `state_record_and_type`, are not imported.

## Development

The project uses `Maven 3` and `JDK 11` and above. It has been built and tested with JDK 25 and Maven 3.9.

### Build

Build the release plugin JAR with Maven

```shell script
mvn clean package
```

You will find the built JAR in `sonar-erlang-plugin/target/sonar-erlang-plugin.jar`

### Test

Run all unit tests with

```shell script
mvn test
```

To run the tests together with the packaging and license header checks, use `clean`:

```shell script
mvn clean verify
```

Without `clean`, the jarjar step in `sslr-erlang-toolkit` can skip repackaging when it finds the output of an
earlier build, and the jar size check then fails.

### Integration testing

First, you can bring up a local SonarQube server instance using `docker` by running

```shell script
docker compose up -d
```

This will run a SonarQube instance in Docker and mount necessary volumes.

To install the built plugin jar, you must copy it to the following path like so after `mvn package`:

```shell script
cp ./sonar-erlang-plugin/target/sonar-erlang-plugin.jar ./sonar/extensions/plugins/sonar-erlang-plugin.jar
```

After that, access the server's dashboard (usually `localhost:9000`) with initial credentials `admin:admin`
Then, restart the server instance and accept the loaded plugin.

Now, create a new project with the project key `Erlang::erlcount` and save the access token.

Finally, navigate to the sample project in [sonar-erlang-plugin/src/test/resources/org/sonar/plugins/erlang/erlcount](./sonar-erlang-plugin/src/test/resources/org/sonar/plugins/erlang/erlcount) and run the `sonar-scanner` CLI:

```shell
sonar-scanner -Dsonar.login=<YOUR-TOKEN>
```

Once the scan is complete, you can view the results of the analysis in the dashboard, or fetch the metrics using the web API.

### Docker build

A basic `Dockerfile` is provided to build the plugin without installing JDK and Maven.  To make integration test processes easier it is directly written into `./sonar/extensions/plugins`:

```shell
docker build --target export -o- . | tar xv -C ./sonar/extensions/plugins/
```

You can easily debug and inspect the entire build process without using the final `export` target.  This command produces an image containing all the temporary build artifacts and outcomes of the build process:

```shell
docker build . -t sonar-erlang-build
```

### Contributing

Bug reports and feature suggestions are welcome through the [issue forms](https://github.com/mikewoo/sonar-erlang/issues/new/choose).
If possible, include useful data such as logs, code examples and the versions of the plugin and SonarQube.
See [CONTRIBUTING.md](CONTRIBUTING.md) for how to build the plugin and submit changes.

## Security

Please report security vulnerabilities privately as described in [SECURITY.md](SECURITY.md), not in a public issue.

## License

This plugin is licensed under the GNU Lesser General Public License, version 3 or (at your option) any
later version. See [COPYING.LESSER](COPYING.LESSER), and [COPYING](COPYING) for the GNU General Public
License that it builds on.
