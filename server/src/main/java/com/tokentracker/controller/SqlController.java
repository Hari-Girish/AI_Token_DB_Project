package com.tokentracker.controller;

import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sql")
public class SqlController {
  private static final int MAX_ROWS = 500;
  private static final Set<String> ALLOWED_START_TOKENS = Set.of("select", "with", "explain", "insert", "update", "delete", "replace");
  private static final Set<String> TRANSACTION_START_TOKENS = Set.of("begin");
  private static final Set<String> REJECTED_TOKENS = Set.of(
      "alter",
      "analyze",
      "attach",
      "create",
      "detach",
      "drop",
      "pragma",
      "reindex",
      "release",
      "savepoint",
      "truncate",
      "vacuum");

  private final JdbcTemplate jdbcTemplate;

  public SqlController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  private static final Set<String> DML_START_TOKENS = Set.of("insert", "update", "delete", "replace");

  @PostMapping("/query")
  public SqlQueryResponse query(@RequestBody SqlQueryRequest request) {
    String sql = validateSql(request);
    String firstToken = tokenizeSql(sql).getFirst();

    if (DML_START_TOKENS.contains(firstToken)) {
      List<String> statements = splitStatements(sql);
      int totalAffected = 0;
      for (String stmt : statements) {
        if (stmt.isBlank()) continue;
        totalAffected += jdbcTemplate.update(stmt);
      }
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("result", totalAffected + " row(s) affected");
      return new SqlQueryResponse(List.of("result"), List.of(row), 1);
    }

    return jdbcTemplate.query(connection -> {
      var statement = connection.prepareStatement(sql);
      statement.setMaxRows(MAX_ROWS);
      return statement;
    }, resultSet -> {
      ResultSetMetaData metadata = resultSet.getMetaData();
      int columnCount = metadata.getColumnCount();
      List<String> columns = new ArrayList<>(columnCount);
      for (int i = 1; i <= columnCount; i++) {
        String label = metadata.getColumnLabel(i);
        columns.add(label == null || label.isBlank() ? metadata.getColumnName(i) : label);
      }

      List<Map<String, Object>> rows = new ArrayList<>();
      while (resultSet.next() && rows.size() < MAX_ROWS) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 1; i <= columnCount; i++) {
          row.put(columns.get(i - 1), resultSet.getObject(i));
        }
        rows.add(row);
      }

      return new SqlQueryResponse(columns, rows, rows.size());
    });
  }

  @PostMapping("/transaction")
  public SqlQueryResponse executeTransaction(@RequestBody SqlQueryRequest request) {
    if (request == null || request.sql() == null || request.sql().isBlank()) {
      throw new InvalidSqlQueryException("sql is required");
    }

    String sql = request.sql().trim();
    List<String> tokens = tokenizeSql(sql);
    if (tokens.isEmpty() || !TRANSACTION_START_TOKENS.contains(tokens.getFirst())) {
      throw new InvalidSqlQueryException("transaction sql must start with BEGIN");
    }

    for (String token : tokens) {
      if (REJECTED_TOKENS.contains(token)) {
        throw new InvalidSqlQueryException("sql contains a disallowed statement or command: " + token);
      }
    }

    List<String> statements = splitStatements(sql);
    List<Map<String, Object>> results = new ArrayList<>();

    jdbcTemplate.execute((java.sql.Connection connection) -> {
      boolean originalAutoCommit = connection.getAutoCommit();
      connection.setAutoCommit(true);
      try {
        for (String stmt : statements) {
          String trimmed = stmt.trim();
          if (trimmed.isEmpty()) continue;
          try (java.sql.Statement s = connection.createStatement()) {
            boolean hasResultSet = s.execute(trimmed);
            if (hasResultSet) {
              try (java.sql.ResultSet rs = s.getResultSet()) {
                ResultSetMetaData meta = rs.getMetaData();
                int cols = meta.getColumnCount();
                while (rs.next()) {
                  Map<String, Object> row = new LinkedHashMap<>();
                  for (int i = 1; i <= cols; i++) {
                    row.put(meta.getColumnLabel(i), rs.getObject(i));
                  }
                  results.add(row);
                }
              }
            } else {
              Map<String, Object> row = new LinkedHashMap<>();
              row.put("result", trimmed.toUpperCase(Locale.ROOT).startsWith("COMMIT")
                  ? "Transaction committed successfully"
                  : trimmed.toUpperCase(Locale.ROOT).startsWith("ROLLBACK")
                      ? "Transaction rolled back"
                      : s.getUpdateCount() + " row(s) affected");
              results.add(row);
            }
          }
        }
      } finally {
        connection.setAutoCommit(originalAutoCommit);
      }
      return null;
    });

    List<String> columns = results.isEmpty() ? List.of("result") : new ArrayList<>(results.getFirst().keySet());
    return new SqlQueryResponse(columns, results, results.size());
  }

  @ExceptionHandler(InvalidSqlQueryException.class)
  public ResponseEntity<Map<String, String>> handleInvalidSql(InvalidSqlQueryException exception) {
    return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
  }

  @ExceptionHandler(DataAccessException.class)
  public ResponseEntity<Map<String, String>> handleDataAccess(DataAccessException exception) {
    String message = exception.getMostSpecificCause() == null
        ? exception.getMessage()
        : exception.getMostSpecificCause().getMessage();
    return ResponseEntity.badRequest().body(Map.of("error", message));
  }

  private static List<String> splitStatements(String sql) {
    List<String> statements = new ArrayList<>();
    StringBuilder current = new StringBuilder();
    int index = 0;
    while (index < sql.length()) {
      char c = sql.charAt(index);
      if (c == '\'') {
        int end = skipQuoted(sql, index, '\'');
        current.append(sql, index, end);
        index = end;
      } else if (c == '"') {
        int end = skipQuoted(sql, index, '"');
        current.append(sql, index, end);
        index = end;
      } else if (c == ';') {
        String stmt = current.toString().trim();
        if (!stmt.isEmpty()) {
          statements.add(stmt);
        }
        current.setLength(0);
        index++;
      } else {
        current.append(c);
        index++;
      }
    }
    String remaining = current.toString().trim();
    if (!remaining.isEmpty()) {
      statements.add(remaining);
    }
    return statements;
  }

  private static String validateSql(SqlQueryRequest request) {
    if (request == null || request.sql() == null || request.sql().isBlank()) {
      throw new InvalidSqlQueryException("sql is required");
    }

    String sql = request.sql().trim();
    List<String> tokens = tokenizeSql(sql);
    if (tokens.isEmpty()) {
      throw new InvalidSqlQueryException("sql must contain a read-only statement");
    }

    String firstToken = tokens.getFirst();
    if (!ALLOWED_START_TOKENS.contains(firstToken)) {
      throw new InvalidSqlQueryException("sql must start with SELECT, WITH, EXPLAIN, INSERT, UPDATE, DELETE, or BEGIN");
    }

    for (String token : tokens) {
      if (REJECTED_TOKENS.contains(token)) {
        throw new InvalidSqlQueryException("sql contains a disallowed statement or command: " + token);
      }
    }

    if (!DML_START_TOKENS.contains(firstToken) && hasMultipleStatements(sql)) {
      throw new InvalidSqlQueryException("sql must contain only one statement");
    }

    return stripTrailingStatementTerminator(sql);
  }

  private static List<String> tokenizeSql(String sql) {
    List<String> tokens = new ArrayList<>();
    int index = 0;
    while (index < sql.length()) {
      char current = sql.charAt(index);
      if (current == '\'') {
        index = skipQuoted(sql, index, '\'');
      } else if (current == '"') {
        index = skipQuoted(sql, index, '"');
      } else if (current == '[') {
        index = skipBracketQuoted(sql, index);
      } else if (current == '-' && index + 1 < sql.length() && sql.charAt(index + 1) == '-') {
        index = skipLineComment(sql, index + 2);
      } else if (current == '/' && index + 1 < sql.length() && sql.charAt(index + 1) == '*') {
        index = skipBlockComment(sql, index + 2);
      } else if (Character.isLetter(current) || current == '_') {
        int start = index;
        index++;
        while (index < sql.length()) {
          char next = sql.charAt(index);
          if (!Character.isLetterOrDigit(next) && next != '_') {
            break;
          }
          index++;
        }
        tokens.add(sql.substring(start, index).toLowerCase(Locale.ROOT));
      } else {
        index++;
      }
    }
    return tokens;
  }

  private static boolean hasMultipleStatements(String sql) {
    boolean foundTerminator = false;
    int index = 0;
    while (index < sql.length()) {
      char current = sql.charAt(index);
      if (current == '\'') {
        index = skipQuoted(sql, index, '\'');
      } else if (current == '"') {
        index = skipQuoted(sql, index, '"');
      } else if (current == '[') {
        index = skipBracketQuoted(sql, index);
      } else if (current == '-' && index + 1 < sql.length() && sql.charAt(index + 1) == '-') {
        index = skipLineComment(sql, index + 2);
      } else if (current == '/' && index + 1 < sql.length() && sql.charAt(index + 1) == '*') {
        index = skipBlockComment(sql, index + 2);
      } else if (current == ';') {
        if (foundTerminator || hasNonCommentContent(sql, index + 1)) {
          return true;
        }
        foundTerminator = true;
        index++;
      } else {
        index++;
      }
    }
    return false;
  }

  private static boolean hasNonCommentContent(String sql, int index) {
    while (index < sql.length()) {
      char current = sql.charAt(index);
      if (Character.isWhitespace(current)) {
        index++;
      } else if (current == '-' && index + 1 < sql.length() && sql.charAt(index + 1) == '-') {
        index = skipLineComment(sql, index + 2);
      } else if (current == '/' && index + 1 < sql.length() && sql.charAt(index + 1) == '*') {
        index = skipBlockComment(sql, index + 2);
      } else {
        return true;
      }
    }
    return false;
  }

  private static String stripTrailingStatementTerminator(String sql) {
    int end = sql.length() - 1;
    while (end >= 0 && Character.isWhitespace(sql.charAt(end))) {
      end--;
    }
    return end >= 0 && sql.charAt(end) == ';' ? sql.substring(0, end).trim() : sql;
  }

  private static int skipQuoted(String sql, int index, char quote) {
    index++;
    while (index < sql.length()) {
      if (sql.charAt(index) == quote) {
        if (index + 1 < sql.length() && sql.charAt(index + 1) == quote) {
          index += 2;
        } else {
          return index + 1;
        }
      } else {
        index++;
      }
    }
    return index;
  }

  private static int skipBracketQuoted(String sql, int index) {
    index++;
    while (index < sql.length() && sql.charAt(index) != ']') {
      index++;
    }
    return index < sql.length() ? index + 1 : index;
  }

  private static int skipLineComment(String sql, int index) {
    while (index < sql.length() && sql.charAt(index) != '\n' && sql.charAt(index) != '\r') {
      index++;
    }
    return index;
  }

  private static int skipBlockComment(String sql, int index) {
    while (index + 1 < sql.length()) {
      if (sql.charAt(index) == '*' && sql.charAt(index + 1) == '/') {
        return index + 2;
      }
      index++;
    }
    return sql.length();
  }

  public record SqlQueryRequest(String sql) {}

  public record SqlQueryResponse(
      List<String> columns,
      List<Map<String, Object>> rows,
      int rowCount) {}

  private static final class InvalidSqlQueryException extends RuntimeException {
    private InvalidSqlQueryException(String message) {
      super(message);
    }
  }
}
