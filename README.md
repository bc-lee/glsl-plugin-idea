# GLSL (Fork)
[Forked GitHub Repository](https://github.com/bc-lee/glsl-plugin-idea)

--------------

[![Downloads](https://img.shields.io/jetbrains/plugin/d/18470-glsl)](https://plugins.jetbrains.com/plugin/18470-glsl/reviews)
[![Rating](https://img.shields.io/jetbrains/plugin/r/stars/18470-glsl)](https://plugins.jetbrains.com/plugin/18470-glsl/reviews)
### [Donation with PayPal](https://www.paypal.com/donate/?hosted_button_id=FVDM2Z3ESPC5Y)

# GLSL Plugin
GLSL plugin support for JetBrains IDE's.
Feel free to report any issue, problem, bug or add any request.

[Plugin Page](https://plugins.jetbrains.com/plugin/18470-glsl)


## Development

Use Java 21 for local development and validation.

Common tasks:

```bash
./gradlew buildPlugin
./gradlew runIde
./gradlew verifyPlugin
```

## Generated Sources

GrammarKit and JFlex outputs are generated automatically during the build into:

```text
build/generated/grammarkit/
```

You do not need to generate grammar sources manually before normal development.

## Tests

Run tests with:

```bash
./gradlew test
```

Some reference tests are currently flaky when run as part of the full suite and are being tracked separately.
