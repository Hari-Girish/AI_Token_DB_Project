package com.tokentracker.controller;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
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
@RequestMapping("/api/companies")
public class CompanyController {
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;

  public CompanyController(JdbcTemplate jdbcTemplate, TransactionTemplate transactionTemplate) {
    this.jdbcTemplate = jdbcTemplate;
    this.transactionTemplate = transactionTemplate;
  }

  @GetMapping
  public List<CompanyResponse> listCompanies() {
    return jdbcTemplate.query(
        """
        SELECT c.company_id, c.plan_id, p.plan_name, c.company_address, c.company_name
        FROM Company c
        LEFT JOIN Plan p ON c.plan_id = p.plan_id
        ORDER BY c.company_id
        """,
        (rs, rowNum) -> new CompanyResponse(
            rs.getInt("company_id"),
            rs.getObject("plan_id", Integer.class),
            rs.getString("plan_name"),
            rs.getString("company_address"),
            rs.getString("company_name")));
  }

  @GetMapping("/{id}")
  public ResponseEntity<CompanyResponse> getCompany(@PathVariable int id) {
    return findCompany(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
  }

  @PostMapping
  public ResponseEntity<CompanyResponse> createCompany(@RequestBody CompanyRequest request) {
    jdbcTemplate.update(
        """
        INSERT INTO Company (company_id, plan_id, company_address, company_name)
        VALUES (?, ?, ?, ?)
        """,
        request.company_id(),
        request.plan_id(),
        request.company_address(),
        request.company_name());

    return findCompany(request.company_id())
        .map(company -> ResponseEntity.created(URI.create("/api/companies/" + company.company_id())).body(company))
        .orElseGet(() -> ResponseEntity.internalServerError().build());
  }

  @PutMapping("/{id}")
  public ResponseEntity<CompanyResponse> updateCompany(@PathVariable int id, @RequestBody CompanyRequest request) {
    int rows = jdbcTemplate.update(
        """
        UPDATE Company
        SET plan_id = ?, company_address = ?, company_name = ?
        WHERE company_id = ?
        """,
        request.plan_id(),
        request.company_address(),
        request.company_name(),
        id);

    if (rows == 0) {
      return ResponseEntity.notFound().build();
    }

    return findCompany(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteCompany(@PathVariable int id) {
    int rows = jdbcTemplate.update("DELETE FROM Company WHERE company_id = ?", id);
    return rows == 0 ? ResponseEntity.notFound().build() : ResponseEntity.noContent().build();
  }

  @PostMapping("/onboard")
  public ResponseEntity<OnboardResponse> onboardCompany(@RequestBody OnboardRequest request) {
    return transactionTemplate.execute(status -> {
      try {
        jdbcTemplate.update("BEGIN TRANSACTION");

        jdbcTemplate.update(
            """
            INSERT INTO Plan (
              plan_id, vendor_id, max_prompts_per_week, price_per_token, plan_name, discount_percentage
            )
            VALUES (?, ?, ?, ?, ?, ?)
            """,
            request.plan_id(),
            request.vendor_id(),
            request.max_prompts_per_week(),
            request.price_per_token(),
            request.plan_name(),
            request.discount_percentage());

        jdbcTemplate.update(
            """
            INSERT INTO Company (company_id, plan_id, company_address, company_name)
            VALUES (?, ?, ?, ?)
            """,
            request.company_id(),
            request.plan_id(),
            request.company_address(),
            request.company_name());

        jdbcTemplate.update(
            """
            INSERT INTO Department (department_id, company_id, region, department_name)
            VALUES (?, ?, ?, ?)
            """,
            request.department_id(),
            request.company_id(),
            request.region(),
            request.department_name());

        jdbcTemplate.update("COMMIT");

        return ResponseEntity.created(URI.create("/api/companies/" + request.company_id()))
            .body(new OnboardResponse(request.plan_id(), request.company_id(), request.department_id()));
      } catch (Exception e) {
        jdbcTemplate.update("ROLLBACK");
        throw e;
      }
    });
  }

  private Optional<CompanyResponse> findCompany(int id) {
    try {
      return Optional.ofNullable(jdbcTemplate.queryForObject(
          """
          SELECT c.company_id, c.plan_id, p.plan_name, c.company_address, c.company_name
          FROM Company c
          LEFT JOIN Plan p ON c.plan_id = p.plan_id
          WHERE c.company_id = ?
          """,
          (rs, rowNum) -> new CompanyResponse(
              rs.getInt("company_id"),
              rs.getObject("plan_id", Integer.class),
              rs.getString("plan_name"),
              rs.getString("company_address"),
              rs.getString("company_name")),
          id));
    } catch (EmptyResultDataAccessException ex) {
      return Optional.empty();
    }
  }

  private record CompanyRequest(
      Integer company_id,
      Integer plan_id,
      String company_address,
      String company_name) {}

  private record CompanyResponse(
      Integer company_id,
      Integer plan_id,
      String plan_name,
      String company_address,
      String company_name) {}

  private record OnboardRequest(
      Integer plan_id,
      Integer vendor_id,
      Integer max_prompts_per_week,
      Double price_per_token,
      String plan_name,
      Double discount_percentage,
      Integer company_id,
      String company_address,
      String company_name,
      Integer department_id,
      String department_name,
      String region) {}

  private record OnboardResponse(Integer plan_id, Integer company_id, Integer department_id) {}
}
