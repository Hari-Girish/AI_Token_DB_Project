package com.tokentracker.controller;

import java.util.List;
import java.util.Map;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;

  public EmployeeController(JdbcTemplate jdbcTemplate, TransactionTemplate transactionTemplate) {
    this.jdbcTemplate = jdbcTemplate;
    this.transactionTemplate = transactionTemplate;
  }

  @GetMapping
  public List<Map<String, Object>> listEmployees() {
    return jdbcTemplate.queryForList("""
        SELECT e.ssn,
               e.department_id,
               e.chat_history_id,
               e.name,
               d.department_name,
               d.company_id,
               c.company_name
        FROM Employee e
        JOIN Department d ON e.department_id = d.department_id
        JOIN Company c ON d.company_id = c.company_id
        ORDER BY e.name
        """);
  }

  @GetMapping("/{ssn}")
  public ResponseEntity<Map<String, Object>> getEmployee(@PathVariable String ssn) {
    try {
      return ResponseEntity.ok(jdbcTemplate.queryForMap("""
          SELECT e.ssn,
                 e.department_id,
                 e.chat_history_id,
                 e.name,
                 d.department_name,
                 d.company_id,
                 c.company_name
          FROM Employee e
          JOIN Department d ON e.department_id = d.department_id
          JOIN Company c ON d.company_id = c.company_id
          WHERE e.ssn = ?
          """, ssn));
    } catch (EmptyResultDataAccessException ex) {
      return ResponseEntity.notFound().build();
    }
  }

  @PostMapping
  public ResponseEntity<Map<String, Object>> createEmployee(@RequestBody Map<String, Object> body) {
    String ssn = requireString(body, "ssn");
    Integer departmentId = requireInteger(body, "department_id");
    Integer chatHistoryId = optionalInteger(body, "chat_history_id");
    String name = requireString(body, "name");

    jdbcTemplate.update("""
        INSERT INTO Employee (ssn, department_id, chat_history_id, name)
        VALUES (?, ?, ?, ?)
        """, ssn, departmentId, chatHistoryId, name);

    return ResponseEntity.status(HttpStatus.CREATED).body(Map.<String, Object>of("ssn", ssn));
  }

  @PutMapping("/{ssn}")
  public ResponseEntity<Map<String, Object>> updateEmployee(
      @PathVariable String ssn,
      @RequestBody Map<String, Object> body) {
    Integer departmentId = requireInteger(body, "department_id");
    Integer chatHistoryId = optionalInteger(body, "chat_history_id");
    String name = requireString(body, "name");

    int updated = jdbcTemplate.update("""
        UPDATE Employee
        SET department_id = ?, chat_history_id = ?, name = ?
        WHERE ssn = ?
        """, departmentId, chatHistoryId, name, ssn);

    if (updated == 0) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.ok(Map.<String, Object>of("ssn", ssn));
  }

  @DeleteMapping("/{ssn}")
  public ResponseEntity<Void> deleteEmployee(@PathVariable String ssn) {
    int deleted = jdbcTemplate.update("DELETE FROM Employee WHERE ssn = ?", ssn);
    if (deleted == 0) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/log-prompt")
  public ResponseEntity<Map<String, Object>> logPrompt(@RequestBody Map<String, Object> body) {
    Integer promptId = optionalInteger(body, "prompt_id");
    Integer modelId = requireInteger(body, "model_id");
    String promptDate = optionalString(body, "prompt_date");
    Integer tokenUsage = optionalInteger(body, "token_usage");
    String promptTime = optionalString(body, "prompt_time");
    Integer chatHistoryId = optionalInteger(body, "chat_history_id");
    String usageType = optionalString(body, "usage_type");

    return transactionTemplate.execute(status -> {
      try {
        jdbcTemplate.update("BEGIN TRANSACTION");

        Integer savedPromptId = promptId != null
            ? insertPromptWithId(promptId, modelId, promptDate, tokenUsage, promptTime)
            : insertPrompt(modelId, promptDate, tokenUsage, promptTime);

        Integer savedChatHistoryId = chatHistoryId != null
            ? insertChatHistoryWithId(chatHistoryId, savedPromptId, usageType)
            : insertChatHistory(savedPromptId, usageType);

        jdbcTemplate.update("COMMIT");

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.<String, Object>of(
            "prompt_id", savedPromptId,
            "chat_history_id", savedChatHistoryId));
      } catch (Exception e) {
        jdbcTemplate.update("ROLLBACK");
        throw e;
      }
    });
  }

  private Integer insertPromptWithId(
      Integer promptId,
      Integer modelId,
      String promptDate,
      Integer tokenUsage,
      String promptTime) {
    jdbcTemplate.update("""
        INSERT INTO Prompt (prompt_id, model_id, prompt_date, token_usage, prompt_time)
        VALUES (?, ?, ?, ?, ?)
        """, promptId, modelId, promptDate, tokenUsage, promptTime);
    return promptId;
  }

  private Integer insertPrompt(Integer modelId, String promptDate, Integer tokenUsage, String promptTime) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(connection -> {
      var statement = connection.prepareStatement(
          "INSERT INTO Prompt (model_id, prompt_date, token_usage, prompt_time) VALUES (?, ?, ?, ?)",
          new String[] {"prompt_id"});
      statement.setInt(1, modelId);
      statement.setString(2, promptDate);
      if (tokenUsage == null) {
        statement.setObject(3, null);
      } else {
        statement.setInt(3, tokenUsage);
      }
      statement.setString(4, promptTime);
      return statement;
    }, keyHolder);
    return keyHolder.getKey().intValue();
  }

  private Integer insertChatHistoryWithId(Integer chatHistoryId, Integer promptId, String usageType) {
    jdbcTemplate.update("""
        INSERT INTO ChatHistory (chat_history_id, prompt_id, usage_type)
        VALUES (?, ?, ?)
        """, chatHistoryId, promptId, usageType);
    return chatHistoryId;
  }

  private Integer insertChatHistory(Integer promptId, String usageType) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(connection -> {
      var statement = connection.prepareStatement(
          "INSERT INTO ChatHistory (prompt_id, usage_type) VALUES (?, ?)",
          new String[] {"chat_history_id"});
      statement.setInt(1, promptId);
      statement.setString(2, usageType);
      return statement;
    }, keyHolder);
    return keyHolder.getKey().intValue();
  }

  private static String requireString(Map<String, Object> body, String key) {
    String value = optionalString(body, key);
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(key + " is required");
    }
    return value;
  }

  private static String optionalString(Map<String, Object> body, String key) {
    Object value = body.get(key);
    return value == null ? null : value.toString();
  }

  private static Integer requireInteger(Map<String, Object> body, String key) {
    Integer value = optionalInteger(body, key);
    if (value == null) {
      throw new IllegalArgumentException(key + " is required");
    }
    return value;
  }

  private static Integer optionalInteger(Map<String, Object> body, String key) {
    Object value = body.get(key);
    if (value == null || value.toString().isBlank()) {
      return null;
    }
    if (value instanceof Number number) {
      return number.intValue();
    }
    return Integer.valueOf(value.toString());
  }
}
