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
@RequestMapping("/api/plans")
public class PlanController {
  private final JdbcTemplate jdbcTemplate;

  public PlanController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @GetMapping
  public List<PlanListResponse> listPlans() {
    return jdbcTemplate.query(
        """
        SELECT p.plan_id, p.vendor_id, v.vendor_name, p.max_prompts_per_week,
               p.price_per_token, p.plan_name, p.discount_percentage
        FROM Plan p
        JOIN Vendors v ON v.vendor_id = p.vendor_id
        ORDER BY p.plan_id
        """,
        (rs, rowNum) -> new PlanListResponse(
            rs.getInt("plan_id"),
            rs.getInt("vendor_id"),
            rs.getString("vendor_name"),
            nullableInteger(rs.getObject("max_prompts_per_week")),
            nullableDouble(rs.getObject("price_per_token")),
            rs.getString("plan_name"),
            nullableDouble(rs.getObject("discount_percentage"))));
  }

  @GetMapping("/{id}")
  public ResponseEntity<PlanResponse> getPlan(@PathVariable int id) {
    return findPlan(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
  }

  @PostMapping
  public ResponseEntity<PlanResponse> createPlan(@RequestBody PlanRequest request) {
    int planId = requiredInt(request.plan_id(), "plan_id");
    jdbcTemplate.update(
        """
        INSERT INTO Plan (
          plan_id, vendor_id, max_prompts_per_week, price_per_token, plan_name, discount_percentage
        )
        VALUES (?, ?, ?, ?, ?, ?)
        """,
        planId,
        requiredInt(request.vendor_id(), "vendor_id"),
        optionalInt(request.max_prompts_per_week()),
        optionalDouble(request.price_per_token()),
        requiredString(request.plan_name(), "plan_name"),
        optionalDouble(request.discount_percentage()));

    return findPlan(planId)
        .map(plan -> ResponseEntity.created(URI.create("/api/plans/" + plan.plan_id())).body(plan))
        .orElseGet(() -> ResponseEntity.internalServerError().build());
  }

  @PutMapping("/{id}")
  public ResponseEntity<PlanResponse> updatePlan(@PathVariable int id, @RequestBody PlanRequest request) {
    int rows = jdbcTemplate.update(
        """
        UPDATE Plan
        SET vendor_id = ?,
            max_prompts_per_week = ?,
            price_per_token = ?,
            plan_name = ?,
            discount_percentage = ?
        WHERE plan_id = ?
        """,
        requiredInt(request.vendor_id(), "vendor_id"),
        optionalInt(request.max_prompts_per_week()),
        optionalDouble(request.price_per_token()),
        requiredString(request.plan_name(), "plan_name"),
        optionalDouble(request.discount_percentage()),
        id);

    if (rows == 0) {
      return ResponseEntity.notFound().build();
    }

    return findPlan(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deletePlan(@PathVariable int id) {
    int rows = jdbcTemplate.update("DELETE FROM Plan WHERE plan_id = ?", id);
    return rows == 0 ? ResponseEntity.notFound().build() : ResponseEntity.noContent().build();
  }

  private Optional<PlanResponse> findPlan(Integer id) {
    try {
      return Optional.ofNullable(jdbcTemplate.queryForObject(
          """
          SELECT plan_id, vendor_id, max_prompts_per_week, price_per_token, plan_name, discount_percentage
          FROM Plan
          WHERE plan_id = ?
          """,
          (rs, rowNum) -> new PlanResponse(
              rs.getInt("plan_id"),
              rs.getInt("vendor_id"),
              nullableInteger(rs.getObject("max_prompts_per_week")),
              nullableDouble(rs.getObject("price_per_token")),
              rs.getString("plan_name"),
              nullableDouble(rs.getObject("discount_percentage"))),
          id));
    } catch (EmptyResultDataAccessException ex) {
      return Optional.empty();
    }
  }

  private static Integer nullableInteger(Object value) {
    return value == null ? null : ((Number) value).intValue();
  }

  private static Double nullableDouble(Object value) {
    return value == null ? null : ((Number) value).doubleValue();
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

  private static Double optionalDouble(Object value) {
    if (value == null || value.toString().isBlank()) {
      return null;
    }
    return value instanceof Number number ? number.doubleValue() : Double.parseDouble(value.toString());
  }

  public record PlanRequest(
      Object plan_id,
      Object vendor_id,
      Object max_prompts_per_week,
      Object price_per_token,
      String plan_name,
      Object discount_percentage) {}

  public record PlanResponse(
      Integer plan_id,
      Integer vendor_id,
      Integer max_prompts_per_week,
      Double price_per_token,
      String plan_name,
      Double discount_percentage) {}

  public record PlanListResponse(
      Integer plan_id,
      Integer vendor_id,
      String vendor_name,
      Integer max_prompts_per_week,
      Double price_per_token,
      String plan_name,
      Double discount_percentage) {}
}
