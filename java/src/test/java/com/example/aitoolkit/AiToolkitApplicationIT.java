package com.example.aitoolkit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

@SpringBootTest(properties = "database.url=InMemory")
class AiToolkitApplicationIT {

  private final ApplicationContext context;

  @Autowired
  AiToolkitApplicationIT(ApplicationContext context) {
    this.context = context;
  }

  @Test
  void applicationContextStartsWithTheApplicationBean() {
    assertThat(context.getBeansOfType(AiToolkitApplication.class)).hasSize(1);
  }
}
