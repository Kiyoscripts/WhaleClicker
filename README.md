# Whale Clicker — source

Start with **[PROJECT.md](PROJECT.md)**: what the original app was, the full changelog,
build instructions, the deliberate deviations from the original, and the honest list of
what is still unverified.

## Build
```bash
cp local.properties.example local.properties   # set sdk.dir for your machine
flock .build.lock bash -c 'JAVA_HOME=/path/to/jdk21 ./gradlew :app:assembleDebug --console=plain > build.log 2>&1; echo "GRADLE_EXIT=$?" >> build.log'
```
One Gradle run at a time; keep `gradle.properties` limits as-is.

Off-device tests (pure JVM, no Gradle):
```bash
javac -d /tmp/t tests-jvm/HumanizerTest.java app/src/main/java/com/lcs/tapper/human/*.java && java -cp /tmp/t HumanizerTest
```

## Docs
`PROJECT.md` · `INTEGRATION.md` · `WAVE4..WAVE10-REPORT.md` · `report-architecture.md` ·
`report-bugs.md` · `report-detection-design.md` · `report-z-package.md` ·
`doc/panel-mock.html` (UI states) · `doc/dict.tsv` (translation glossary)
