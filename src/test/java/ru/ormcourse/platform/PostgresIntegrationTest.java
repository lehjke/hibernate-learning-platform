package ru.ormcourse.platform;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class PostgresIntegrationTest {
  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    String url = System.getenv("TEST_DB_URL");
    if (url != null && !url.isBlank()) {
      registry.add("spring.datasource.url", () -> url);
      registry.add("spring.datasource.username", () -> System.getenv("TEST_DB_USER"));
      registry.add("spring.datasource.password", () -> System.getenv("TEST_DB_PASSWORD"));
      return;
    }
    registry.add("spring.datasource.url", ContainerHolder.POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", ContainerHolder.POSTGRES::getUsername);
    registry.add("spring.datasource.password", ContainerHolder.POSTGRES::getPassword);
  }

  private static class ContainerHolder {
    private static final PostgreSQLContainer<?> POSTGRES =
        new PostgreSQLContainer<>("postgres:16-alpine");

    static {
      POSTGRES.start();
    }
  }
}
