package com.tokentracker.config;

import javax.sql.DataSource;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

@Component
public class DatabaseInitializer implements ApplicationRunner {
  private final DataSource dataSource;
  private final JdbcTemplate jdbcTemplate;

  public DatabaseInitializer(DataSource dataSource, JdbcTemplate jdbcTemplate) {
    this.dataSource = dataSource;
    this.jdbcTemplate = jdbcTemplate;
  }

  @Override
  public void run(ApplicationArguments args) {
    runSqlResource("schema.sql");

    Integer vendorCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM Vendors", Integer.class);
    if (vendorCount != null && vendorCount == 0) {
      runSqlResource("seed.sql");
    }
  }

  private void runSqlResource(String resourcePath) {
    ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
    populator.addScript(new ClassPathResource(resourcePath));
    populator.execute(dataSource);
  }
}
