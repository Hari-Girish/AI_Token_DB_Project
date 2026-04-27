package com.tokentracker.controller;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.EmptyResultDataAccessException;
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
@RequestMapping("/api/models")
public class ModelController {
  private final JdbcTemplate jdbcTemplate;

  public ModelController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @GetMapping
  public List<ModelListResponse> listModels() {
    return jdbcTemplate.query(
        """
        SELECT m.model_id, m.vendor_id, v.vendor_name, m.model_name, m.context_window
        FROM Models m
        JOIN Vendors v ON v.vendor_id = m.vendor_id
        ORDER BY m.model_id
        """,
        (rs, rowNum) -> new ModelListResponse(
            rs.getInt("model_id"),
            rs.getInt("vendor_id"),
            rs.getString("vendor_name"),
            rs.getString("model_name"),
            nullableInteger(rs.getObject("context_window"))));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ModelResponse> getModel(@PathVariable int id) {
    return findModel(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
  }

  @PostMapping
  public ResponseEntity<ModelResponse> createModel(@RequestBody ModelRequest request) {
    int modelId = requiredInt(request.model_id(), "model_id");
    jdbcTemplate.update(
        """
        INSERT INTO Models (model_id, vendor_id, model_name, context_window)
        VALUES (?, ?, ?, ?)
        """,
        modelId,
        requiredInt(request.vendor_id(), "vendor_id"),
        requiredString(request.model_name(), "model_name"),
        optionalInt(request.context_window()));

    return findModel(modelId)
        .map(model -> ResponseEntity.created(URI.create("/api/models/" + model.model_id())).body(model))
        .orElseGet(() -> ResponseEntity.internalServerError().build());
  }

  @PutMapping("/{id}")
  public ResponseEntity<ModelResponse> updateModel(@PathVariable int id, @RequestBody ModelRequest request) {
    int rows = jdbcTemplate.update(
        """
        UPDATE Models
        SET vendor_id = ?, model_name = ?, context_window = ?
        WHERE model_id = ?
        """,
        requiredInt(request.vendor_id(), "vendor_id"),
        requiredString(request.model_name(), "model_name"),
        optionalInt(request.context_window()),
        id);

    if (rows == 0) {
      return ResponseEntity.notFound().build();
    }

    return findModel(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteModel(@PathVariable int id) {
    int rows = jdbcTemplate.update("DELETE FROM Models WHERE model_id = ?", id);
    return rows == 0 ? ResponseEntity.notFound().build() : ResponseEntity.noContent().build();
  }

  private Optional<ModelResponse> findModel(Integer id) {
    try {
      return Optional.ofNullable(jdbcTemplate.queryForObject(
          """
          SELECT model_id, vendor_id, model_name, context_window
          FROM Models
          WHERE model_id = ?
          """,
          (rs, rowNum) -> new ModelResponse(
              rs.getInt("model_id"),
              rs.getInt("vendor_id"),
              rs.getString("model_name"),
              nullableInteger(rs.getObject("context_window"))),
          id));
    } catch (EmptyResultDataAccessException ex) {
      return Optional.empty();
    }
  }

  private static Integer nullableInteger(Object value) {
    return value == null ? null : ((Number) value).intValue();
  }

  private static String requiredString(Object value, String field) {
    if (value == null || value.toString().isBlank()) {
      throw new IllegalArgumentException(field + " is required");
    }
    return value.toString();
  }

  private static int requiredInt(Object value, String field) {
    if (value == null || value.toString().isBlank()) {
      throw new IllegalArgumentException(field + " is required");
    }
    return value instanceof Number number ? number.intValue() : Integer.parseInt(value.toString());
  }

  private static Integer optionalInt(Object value) {
    if (value == null || value.toString().isBlank()) {
      return null;
    }
    return value instanceof Number number ? number.intValue() : Integer.parseInt(value.toString());
  }

  public record ModelRequest(Object model_id, Object vendor_id, String model_name, Object context_window) {}

  public record ModelResponse(Integer model_id, Integer vendor_id, String model_name, Integer context_window) {}

  public record ModelListResponse(
      Integer model_id,
      Integer vendor_id,
      String vendor_name,
      String model_name,
      Integer context_window) {}
}
