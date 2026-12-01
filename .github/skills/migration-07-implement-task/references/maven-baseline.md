# Maven baseline

Reference for the foundation task. Adapt to the architecture. Look up current stable versions at the time of use; do not copy versions from this file. Use the framework's BOM or parent for managed dependencies.

## Required characteristics
- Java version from `config.json` (`target.java.version`) set through `maven.compiler.release`.
- Surefire runs `*Test` classes, Failsafe runs `*IT` classes in `verify`.
- JaCoCo `prepare-agent`, `report` and a `check` rule enforcing the minimum coverage.
- Spotless with google-java-format.
- Maven wrapper checked in (`mvnw`) so CI and developers use the same Maven.
- A single module unless the architecture defines several.

## Surefire and Failsafe
```xml
<plugin>
  <artifactId>maven-surefire-plugin</artifactId>
</plugin>
<plugin>
  <artifactId>maven-failsafe-plugin</artifactId>
  <executions>
    <execution>
      <goals>
        <goal>integration-test</goal>
        <goal>verify</goal>
      </goals>
    </execution>
  </executions>
</plugin>
```
If you set `argLine` anywhere, include `@{argLine}` so the JaCoCo agent is not lost.

## JaCoCo with a coverage floor
```xml
<plugin>
  <groupId>org.jacoco</groupId>
  <artifactId>jacoco-maven-plugin</artifactId>
  <version><!-- current stable --></version>
  <executions>
    <execution>
      <id>prepare-agent</id>
      <goals><goal>prepare-agent</goal></goals>
    </execution>
    <execution>
      <id>report</id>
      <phase>verify</phase>
      <goals><goal>report</goal></goals>
    </execution>
    <execution>
      <id>check</id>
      <phase>verify</phase>
      <goals><goal>check</goal></goals>
      <configuration>
        <rules>
          <rule>
            <element>BUNDLE</element>
            <limits>
              <limit>
                <counter>LINE</counter>
                <value>COVEREDRATIO</value>
                <minimum>0.90</minimum>
              </limit>
            </limits>
          </rule>
        </rules>
        <!-- exclusions: only those listed in the test strategy -->
      </configuration>
    </execution>
  </executions>
</plugin>
```
The `minimum` must equal `quality.coverage.minimum` in `config.json`.

## Spotless
```xml
<plugin>
  <groupId>com.diffplug.spotless</groupId>
  <artifactId>spotless-maven-plugin</artifactId>
  <version><!-- current stable --></version>
  <configuration>
    <java>
      <googleJavaFormat/>
      <removeUnusedImports/>
    </java>
  </configuration>
  <executions>
    <execution>
      <goals><goal>check</goal></goals>
      <phase>verify</phase>
    </execution>
  </executions>
</plugin>
```
Run `mvn spotless:apply` to format and `mvn spotless:check` to verify.

## Notes
- CRAP is computed by crap4java using `mvn ... jacoco:prepare-agent test jacoco:report`, so only tests in the `test` phase (Surefire, `*Test`) count towards CRAP coverage. See `migration-09-quality-gate/references/crap4java.md`.
- Add `maven-enforcer-plugin` rules for the Java and Maven versions if the project needs them.
- Keep the `pom.xml` free of plugins and dependencies the architecture does not need.
