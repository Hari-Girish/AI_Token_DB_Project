package com.tokentracker.controller;

import java.util.List;
import java.util.Map;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/personal-users")
public class PersonalUserController {
  private final JdbcTemplate jdbcTemplate;

  public PersonalUserController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @GetMapping
  public List<Map<String, Object>> listPersonalUsers() {
    return jdbcTemplate.queryForList("""
        SELECT pu.ssn,
               pu.chat_history_id,
               pu.plan_id,
               pu.region,
               p.plan_name
        FROM PersonalUser pu
        LEFT JOIN Plan p ON pu.plan_id = p.plan_id
        ORDER BY pu.ssn
        """);
  }

  @GetMapping("/{ssn}")
  public ResponseEntity<Map<String, Object>> getPersonalUser(@PathVariable String ssn) {
    try {
      return ResponseEntity.ok(jdbcTemplate.queryForMap("""
          SELECT pu.ssn,
                 pu.chat_history_id,
                 pu.plan_id,
                 pu.region,
                 p.plan_name
          FROM PersonalUser pu
          LEFT JOIN Plan p ON pu.plan_id = p.plan_id
          WHERE pu.ssn = ?
          """, ssn));
    } catch (EmptyResultDataAccessException ex) {
      return ResponseEntity.notFound().build();
    }
  }

  @PostMapping
  public ResponseEntity<Map<String, Object>> createPersonalUser(@RequestBody Map<String, Object> body) {
    String ssn = requireString(body, "ssn");
    Integer chatHistoryId = optionalInteger(body, "chat_history_id");
    Integer planId = optionalInteger(body, "plan_id");
    String region = optionalString(body, "region");

    jdbcTemplate.update("""
        INSERT INTO PersonalUser (ssn, chat_history_id, plan_id, region)
        VALUES (?, ?, ?, ?)
        """, ssn, chatHistoryId, planId, region);

    return ResponseEntity.status(HttpStatus.CREATED).body(Map.<String, Object>of("ssn", ssn));
  }

  @PutMapping("/{ssn}")
  public ResponseEntity<Map<String, Object>> updatePersonalUser(
      @PathVariable String ssn,
      @RequestBody Map<String, Object> body) {
    Integer chatHistoryId = optionalInteger(body, "chat_history_id");
    Integer planId = optionalInteger(body, "plan_id");
    String region = optionalString(body, "region");

    int updated = jdbcTemplate.update("""
        UPDATE PersonalUser
        SET chat_history_id = ?, plan_id = ?, region = ?
        WHERE ssn = ?
        """, chatHistoryId, planId, region, ssn);

    if (updated == 0) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.ok(Map.<String, Object>of("ssn", ssn));
  }

  @DeleteMapping("/{ssn}")
  public ResponseEntity<Void> deletePersonalUser(@PathVariable String ssn) {
    int deleted = jdbcTemplate.update("DELETE FROM PersonalUser WHERE ssn = ?", ssn);
    if (deleted == 0) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.noContent().build();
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
