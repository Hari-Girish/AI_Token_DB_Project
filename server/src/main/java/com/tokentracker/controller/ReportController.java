package com.tokentracker.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
  private final JdbcTemplate jdbcTemplate;

  public ReportController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @GetMapping("/employee-spend")
  public Map<String, Object> getEmployeeSpend(
      @RequestParam(required = false) String name,
      @RequestParam(required = false) String department,
      @RequestParam(required = false) String company) {
    StringBuilder sql = new StringBuilder("""
        SELECT COALESCE(SUM(p.token_usage), 0) AS total_tokens,
               COALESCE(SUM(p.token_usage * pl.price_per_token * (1 - COALESCE(pl.discount_percentage, 0) / 100.0)), 0) AS total_spend
        FROM Employee e
        JOIN Department d ON d.department_id = e.department_id
        JOIN Company c ON c.company_id = d.company_id
        LEFT JOIN Plan pl ON pl.plan_id = c.plan_id
        JOIN ChatHistory ch ON ch.chat_history_id = e.chat_history_id
        JOIN Prompt p ON p.prompt_id = ch.prompt_id
        WHERE 1 = 1
        """);
    List<Object> params = new ArrayList<>();

    addEqualsFilter(sql, params, "e.name", name);
    addEqualsFilter(sql, params, "d.department_name", department);
    addEqualsFilter(sql, params, "c.company_name", company);

    return jdbcTemplate.queryForObject(sql.toString(), (rs, rowNum) -> Map.<String, Object>of(
        "total_tokens", rs.getLong("total_tokens"),
        "total_spend", rs.getDouble("total_spend")), params.toArray());
  }

  @GetMapping("/top-employee")
  public Map<String, Object> getTopEmployee(
      @RequestParam(required = false) String company,
      @RequestParam(required = false) String start,
      @RequestParam(required = false) String end) {
    StringBuilder sql = new StringBuilder("""
        SELECT e.name,
               COALESCE(SUM(p.token_usage), 0) AS total_tokens
        FROM Employee e
        JOIN Department d ON d.department_id = e.department_id
        JOIN Company c ON c.company_id = d.company_id
        JOIN ChatHistory ch ON ch.chat_history_id = e.chat_history_id
        JOIN Prompt p ON p.prompt_id = ch.prompt_id
        WHERE 1 = 1
        """);
    List<Object> params = new ArrayList<>();

    addEqualsFilter(sql, params, "c.company_name", company);
    addDateLowerBound(sql, params, start);
    addDateUpperBound(sql, params, end);

    sql.append("""
        GROUP BY e.ssn, e.name
        ORDER BY total_tokens DESC, e.name ASC
        LIMIT 1
        """);

    List<Map<String, Object>> rows = jdbcTemplate.query(sql.toString(), (rs, rowNum) -> Map.<String, Object>of(
        "name", rs.getString("name"),
        "total_tokens", rs.getLong("total_tokens")), params.toArray());
    return rows.isEmpty() ? Map.of("name", "", "total_tokens", 0L) : rows.getFirst();
  }

  @GetMapping("/department-tokens")
  public List<Map<String, Object>> getDepartmentTokens(
      @RequestParam(required = false) String company,
      @RequestParam(required = false) String region,
      @RequestParam(required = false) String start,
      @RequestParam(required = false) String end) {
    StringBuilder sql = new StringBuilder("""
        SELECT d.department_name,
               d.region,
               COALESCE(SUM(p.token_usage), 0) AS total_tokens
        FROM Department d
        JOIN Company c ON c.company_id = d.company_id
        JOIN Employee e ON e.department_id = d.department_id
        JOIN ChatHistory ch ON ch.chat_history_id = e.chat_history_id
        JOIN Prompt p ON p.prompt_id = ch.prompt_id
        WHERE 1 = 1
        """);
    List<Object> params = new ArrayList<>();

    addEqualsFilter(sql, params, "c.company_name", company);
    addEqualsFilter(sql, params, "d.region", region);
    addDateLowerBound(sql, params, start);
    addDateUpperBound(sql, params, end);

    sql.append("""
        GROUP BY d.department_id, d.department_name, d.region
        ORDER BY total_tokens DESC, d.department_name ASC
        """);

    return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("department_name", rs.getString("department_name"));
      row.put("region", rs.getString("region"));
      row.put("total_tokens", rs.getLong("total_tokens"));
      return row;
    }, params.toArray());
  }

  @GetMapping("/top-model")
  public Map<String, Object> getTopModel(@RequestParam(required = false) String company) {
    StringBuilder sql = new StringBuilder("""
        SELECT m.model_name,
               COUNT(p.prompt_id) AS prompt_count,
               COALESCE(SUM(p.token_usage), 0) AS total_tokens,
               COALESCE(SUM(p.token_usage * pl.price_per_token * (1 - COALESCE(pl.discount_percentage, 0) / 100.0)), 0) AS total_spend
        FROM Employee e
        JOIN Department d ON d.department_id = e.department_id
        JOIN Company c ON c.company_id = d.company_id
        LEFT JOIN Plan pl ON pl.plan_id = c.plan_id
        JOIN ChatHistory ch ON ch.chat_history_id = e.chat_history_id
        JOIN Prompt p ON p.prompt_id = ch.prompt_id
        JOIN Models m ON m.model_id = p.model_id
        WHERE 1 = 1
        """);
    List<Object> params = new ArrayList<>();

    addEqualsFilter(sql, params, "c.company_name", company);

    sql.append("""
        GROUP BY m.model_id, m.model_name
        ORDER BY prompt_count DESC, total_tokens DESC, m.model_name ASC
        LIMIT 1
        """);

    List<Map<String, Object>> rows = jdbcTemplate.query(sql.toString(), (rs, rowNum) -> Map.<String, Object>of(
        "model_name", rs.getString("model_name"),
        "prompt_count", rs.getLong("prompt_count"),
        "total_tokens", rs.getLong("total_tokens"),
        "total_spend", rs.getDouble("total_spend")), params.toArray());
    return rows.isEmpty()
        ? Map.of("model_name", "", "prompt_count", 0L, "total_tokens", 0L, "total_spend", 0.0)
        : rows.getFirst();
  }

  @GetMapping("/summary")
  public Map<String, Object> getSummary() {
    return jdbcTemplate.queryForObject("""
        SELECT (SELECT COUNT(*) FROM Company) AS companies,
               (SELECT COUNT(*) FROM Employee) AS employees,
               (SELECT COALESCE(SUM(token_usage), 0) FROM Prompt) AS total_tokens,
               (SELECT COUNT(*) FROM Vendors) AS vendors
        """, (rs, rowNum) -> Map.<String, Object>of(
        "companies", rs.getLong("companies"),
        "employees", rs.getLong("employees"),
        "total_tokens", rs.getLong("total_tokens"),
        "vendors", rs.getLong("vendors")));
  }

  @GetMapping("/vendor-distribution")
  public List<Map<String, Object>> getVendorDistribution() {
    return jdbcTemplate.query("""
        SELECT v.vendor_name,
               COALESCE(SUM(p.token_usage), 0) AS total_tokens,
               ROUND(COALESCE(SUM(p.token_usage), 0) * 100.0 / (SELECT COALESCE(SUM(token_usage), 1) FROM Prompt), 1) AS percentage
        FROM Vendors v
        LEFT JOIN Models m ON m.vendor_id = v.vendor_id
        LEFT JOIN Prompt p ON p.model_id = m.model_id
        GROUP BY v.vendor_id, v.vendor_name
        ORDER BY total_tokens DESC
        LIMIT 5
        """, (rs, rowNum) -> {
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("vendor_name", rs.getString("vendor_name"));
      row.put("total_tokens", rs.getLong("total_tokens"));
      row.put("percentage", rs.getDouble("percentage"));
      return row;
    });
  }

  @GetMapping("/model-leaderboard")
  public List<Map<String, Object>> getModelLeaderboard() {
    return jdbcTemplate.query("""
        SELECT ROW_NUMBER() OVER (ORDER BY COALESCE(SUM(p.token_usage), 0) DESC) AS rank,
               m.model_name,
               v.vendor_name,
               COALESCE(SUM(p.token_usage), 0) AS total_tokens
        FROM Models m
        JOIN Vendors v ON v.vendor_id = m.vendor_id
        LEFT JOIN Prompt p ON p.model_id = m.model_id
        GROUP BY m.model_id, m.model_name, v.vendor_name
        ORDER BY total_tokens DESC
        LIMIT 5
        """, (rs, rowNum) -> {
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("rank", rs.getLong("rank"));
      row.put("model_name", rs.getString("model_name"));
      row.put("vendor_name", rs.getString("vendor_name"));
      row.put("total_tokens", rs.getLong("total_tokens"));
      return row;
    });
  }

  private static void addEqualsFilter(
      StringBuilder sql,
      List<Object> params,
      String column,
      String value) {
    if (value != null && !value.isBlank()) {
      sql.append(" AND ").append(column).append(" = ?\n");
      params.add(value);
    }
  }

  private static void addDateLowerBound(StringBuilder sql, List<Object> params, String value) {
    if (value != null && !value.isBlank()) {
      sql.append(" AND p.prompt_date >= ?\n");
      params.add(value);
    }
  }

  private static void addDateUpperBound(StringBuilder sql, List<Object> params, String value) {
    if (value != null && !value.isBlank()) {
      sql.append(" AND p.prompt_date <= ?\n");
      params.add(value);
    }
  }
}
