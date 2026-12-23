# Security Policy

## Supported versions

Security fixes are provided for the latest release of the plugin only. Please upgrade to the latest release
before reporting a problem and make sure it is still reproducible.

## Reporting a vulnerability

Do not report security vulnerabilities in public issues, pull requests or comments.

Report them privately through GitHub's private vulnerability reporting: open the
[Security tab](https://github.com/mikewoo/sonar-erlang/security) and click **Report a vulnerability**, or go
directly to the [new advisory form](https://github.com/mikewoo/sonar-erlang/security/advisories/new). The
report is visible only to you and the maintainer while it is discussed.

Please include:

- the plugin version and the SonarQube version and edition,
- a description of the vulnerability and its impact,
- reproduction steps, such as the Erlang source, project settings, report file or scanner command,
- any suggested fix or mitigation, if you have one.

The report is reviewed as soon as possible. If the problem is confirmed, a fix is prepared and released, and
the advisory is published with credit to the reporter unless you prefer not to be named.

## Scope

In scope are vulnerabilities in the plugin code and its runtime dependencies, for example a crash or denial of
service caused by a malicious Erlang source file, or a rule, sensor or report importer that handles untrusted
input unsafely.

Out of scope are vulnerabilities in SonarQube Server or the scanner, which should be reported to SonarSource,
and vulnerabilities in the tools that produce the imported reports (EUnit, Common Test, Dialyzer, Xref, Elvis),
which should be reported to their maintainers. False positives and false negatives of rules or other ordinary
bugs without a security impact belong in the [issue tracker](https://github.com/mikewoo/sonar-erlang/issues).
