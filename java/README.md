# Java API

The project targets Java 21 and uses the Maven wrapper:

```powershell
.\mvnw.cmd spotless:apply
.\mvnw.cmd verify
```

For the CRAP check, follow the procedure in [the migration quality-gate reference](../.github/skills/migration-09-quality-gate/references/crap4java.md). From this directory, run the configured tool with:

```powershell
java -jar ..\tools\crap4java\target\crap4java-0.1.0-SNAPSHOT.jar --changed
```
