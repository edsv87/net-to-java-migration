package com.example.aitoolkit.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * TEMPORARY (T-011): with Spring Security on the classpath every request would need a login. This
 * lets every request through so the tasks before the real filter chain are not blocked. T-016
 * replaces this class; it must not stay.
 */
@Configuration(proxyBeanMethods = false)
public class PermitAllSecurityConfiguration {

  @Bean
  SecurityFilterChain permitAllFilterChain(HttpSecurity http) throws Exception {
    return http.authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
        .csrf(AbstractHttpConfigurer::disable)
        .build();
  }
}
