# Contributing

Thanks for helping. Branch from `beta` and open pull requests against `beta`; `main` holds stable releases.

- **Share a widget** (easiest): see [gallery](gallery/README.md).
- **Report a bug**: include your phone, Android version and the widget code.
- **Code**: Kotlin, platform APIs where possible. Run `./gradlew testStableDebugUnitTest assembleStableDebug`.

If you change the widget format, update `docs/SPEC.md`, `docs/frond-widget/SKILL.md` and the tests with it. Pasted widget code is untrusted: validate and limit anything new. Never commit signing keys.
