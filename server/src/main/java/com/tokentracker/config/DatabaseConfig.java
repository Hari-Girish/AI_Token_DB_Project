package com.tokentracker.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class DatabaseConfig {
  @Bean
  public DataSourceTransactionManager transactionManager(DataSource dataSource) {
    return new DataSourceTransactionManager(dataSource);
  }

  @Bean
  public TransactionTemplate transactionTemplate(DataSourceTransactionManager transactionManager) {
    return new TransactionTemplate(transactionManager);
  }

  @Bean
  public DataSource dataSource(@Value("${app.sqlite.path}") String sqlitePath) throws IOException {
    Path databasePath = resolveDatabasePath(sqlitePath);
    Path parentDirectory = databasePath.getParent();
    if (parentDirectory != null) {
      Files.createDirectories(parentDirectory);
    }

    DriverManagerDataSource dataSource = new PragmaEnabledSqliteDataSource();
    dataSource.setDriverClassName("org.sqlite.JDBC");
    dataSource.setUrl("jdbc:sqlite:" + databasePath);
    return dataSource;
  }

  private Path resolveDatabasePath(String sqlitePath) {
    Path configuredPath = Path.of(sqlitePath);
    if (configuredPath.isAbsolute()) {
      return configuredPath;
    }

    Path workingDirectory = Path.of("").toAbsolutePath().normalize();
    if ("server".equals(workingDirectory.getFileName().toString())
        && configuredPath.getNameCount() > 0
        && "server".equals(configuredPath.getName(0).toString())) {
      return workingDirectory.getParent().resolve(configuredPath).normalize();
    }

    return workingDirectory.resolve(configuredPath).normalize();
  }

  private static final class PragmaEnabledSqliteDataSource extends DriverManagerDataSource {
    @Override
    public Connection getConnection() throws SQLException {
      Connection connection = super.getConnection();
      applyPragmas(connection);
      return connection;
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
      Connection connection = super.getConnection(username, password);
      applyPragmas(connection);
      return connection;
    }

    private void applyPragmas(Connection connection) throws SQLException {
      try (Statement statement = connection.createStatement()) {
        statement.execute("PRAGMA foreign_keys = ON");
        statement.execute("PRAGMA journal_mode = WAL");
      }
    }
  }
}
