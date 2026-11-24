package com.example.aitoolkit.config;

import java.time.Instant;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.type.LogicalType;

/**
 * The JSON contract of the .NET service. Names, case-insensitive input, nulls and unknown
 * properties are set with {@code spring.jackson.*} in {@code application.yml}; the timestamp format
 * and the strict reading of text fields need code.
 */
@Configuration(proxyBeanMethods = false)
public class JsonConfiguration {

  @Bean
  JacksonModule dotNetTimestampModule() {
    return new SimpleModule("dotNetTimestamp")
        .addSerializer(Instant.class, new DotNetInstantSerializer());
  }

  /**
   * A JSON number or boolean is not accepted for a text field, as in .NET (probe A.025); Jackson
   * would silently turn {@code 5} into {@code "5"}.
   */
  @Bean
  JsonMapperBuilderCustomizer textIsNotCoercedFromOtherScalars() {
    return builder ->
        builder.withCoercionConfig(
            LogicalType.Textual,
            coercion ->
                coercion
                    .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                    .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                    .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail));
  }
}
