package com.example.aitoolkit.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;
import java.util.regex.Pattern;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

/** The committed settings files must never carry a secret, a token or a credential. */
class ConfigurationFilesTest {

  private static final Pattern SENSITIVE_KEY =
      Pattern.compile("(?i).*(password|secret|token|credential|key).*");

  private static Properties load(String file) {
    YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
    yaml.setResources(new ClassPathResource(file));
    return yaml.getObject();
  }

  @ParameterizedTest
  @ValueSource(strings = {"application.yml", "application-local.yml"})
  void sensitiveSettingsAreEmptyInTheCommittedFile(String file) {
    Properties properties = load(file);

    assertThat(properties.stringPropertyNames())
        .as(file)
        .isNotEmpty()
        .filteredOn(key -> SENSITIVE_KEY.matcher(key).matches())
        .allSatisfy(key -> assertThat(properties.getProperty(key)).as(key).isBlank());
  }

  @ParameterizedTest
  @ValueSource(strings = {"application.yml", "application-local.yml"})
  void noValueLooksLikeAToken(String file) {
    assertThat(load(file).values()).as(file).noneMatch(value -> value.toString().contains("eyJ"));
  }
}
