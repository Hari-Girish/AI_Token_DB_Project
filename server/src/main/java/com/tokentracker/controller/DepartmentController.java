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
@RequestMapping("/api/departments")
public class DepartmentController {
  private final JdbcTemplate jdbcTemplate;

  public DepartmentController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @GetMapping
  public List<DepartmentResponse> listDepartments() {
    return jdbcTemplate.query(
        """
        SELECT d.department_id, d.company_id, c.company_name, d.region, d.department_name
        FROM Department d
        JOIN Company c ON d.company_id = c.company_id
        ORDER BY d.department_id
        """,
        (rs, rowNum) -> new DepartmentResponse(
            rs.getInt("department_id"),
            rs.getInt("company_id"),
            rs.getString("company_name"),
            rs.getString("region"),
            rs.getString("department_name")));
  }

  @GetMapping("/{id}")
  public ResponseEntity<DepartmentResponse> getDepartment(@PathVariable int id) {
    return findDepartment(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
  }

  @PostMapping
  public ResponseEntity<DepartmentResponse> createDepartment(@RequestBody DepartmentRequest request) {
    jdbcTemplate.update(
        """
        INSERT INTO Department (department_id, company_id, region, department_name)
        VALUES (?, ?, ?, ?)
        """,
        request.department_id(),
        request.company_id(),
        request.region(),
        request.department_name());

    return findDepartment(request.department_id())
        .map(department -> ResponseEntity.created(URI.create("/api/departments/" + department.department_id()))
            .body(department))
        .orElseGet(() -> ResponseEntity.internalServerError().build());
  }

  @PutMapping("/{id}")
  public ResponseEntity<DepartmentResponse> updateDepartment(
      @PathVariable int id,
      @RequestBody DepartmentRequest request) {
    int rows = jdbcTemplate.update(
        """
        UPDATE Department
        SET company_id = ?, region = ?, department_name = ?
        WHERE department_id = ?
        """,
        request.company_id(),
        request.region(),
        request.department_name(),
        id);

    if (rows == 0) {
      return ResponseEntity.notFound().build();
    }

    return findDepartment(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteDepartment(@PathVariable int id) {
    int rows = jdbcTemplate.update("DELETE FROM Department WHERE department_id = ?", id);
    return rows == 0 ? ResponseEntity.notFound().build() : ResponseEntity.noContent().build();
  }

  private Optional<DepartmentResponse> findDepartment(int id) {
    try {
      return Optional.ofNullable(jdbcTemplate.queryForObject(
          """
          SELECT d.department_id, d.company_id, c.company_name, d.region, d.department_name
          FROM Department d
          JOIN Company c ON d.company_id = c.company_id
          WHERE d.department_id = ?
          """,
          (rs, rowNum) -> new DepartmentResponse(
              rs.getInt("department_id"),
              rs.getInt("company_id"),
              rs.getString("company_name"),
              rs.getString("region"),
              rs.getString("department_name")),
          id));
    } catch (EmptyResultDataAccessException ex) {
      return Optional.empty();
    }
  }

  private record DepartmentRequest(
      Integer department_id,
      Integer company_id,
      String region,
      String department_name) {}

  private record DepartmentResponse(
      Integer department_id,
      Integer company_id,
      String company_name,
      String region,
      String department_name) {}
}
