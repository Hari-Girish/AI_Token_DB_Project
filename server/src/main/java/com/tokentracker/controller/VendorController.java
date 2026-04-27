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
@RequestMapping("/api/vendors")
public class VendorController {
  private final JdbcTemplate jdbcTemplate;

  public VendorController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @GetMapping
  public List<VendorResponse> listVendors() {
    return jdbcTemplate.query(
        """
        SELECT vendor_id, vendor_name, vendor_address
        FROM Vendors
        ORDER BY vendor_id
        """,
        (rs, rowNum) -> new VendorResponse(
            rs.getInt("vendor_id"),
            rs.getString("vendor_name"),
            rs.getString("vendor_address")));
  }

  @GetMapping("/{id}")
  public ResponseEntity<VendorResponse> getVendor(@PathVariable int id) {
    return findVendor(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
  }

  @PostMapping
  public ResponseEntity<VendorResponse> createVendor(@RequestBody VendorRequest request) {
    int vendorId = requiredInt(request.vendor_id(), "vendor_id");
    jdbcTemplate.update(
        """
        INSERT INTO Vendors (vendor_id, vendor_name, vendor_address)
        VALUES (?, ?, ?)
        """,
        vendorId,
        requiredString(request.vendor_name(), "vendor_name"),
        optionalString(request.vendor_address()));

    return findVendor(vendorId)
        .map(vendor -> ResponseEntity.created(URI.create("/api/vendors/" + vendor.vendor_id())).body(vendor))
        .orElseGet(() -> ResponseEntity.internalServerError().build());
  }

  @PutMapping("/{id}")
  public ResponseEntity<VendorResponse> updateVendor(@PathVariable int id, @RequestBody VendorRequest request) {
    int rows = jdbcTemplate.update(
        """
        UPDATE Vendors
        SET vendor_name = ?, vendor_address = ?
        WHERE vendor_id = ?
        """,
        requiredString(request.vendor_name(), "vendor_name"),
        optionalString(request.vendor_address()),
        id);

    if (rows == 0) {
      return ResponseEntity.notFound().build();
    }

    return findVendor(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteVendor(@PathVariable int id) {
    int rows = jdbcTemplate.update("DELETE FROM Vendors WHERE vendor_id = ?", id);
    return rows == 0 ? ResponseEntity.notFound().build() : ResponseEntity.noContent().build();
  }

  private Optional<VendorResponse> findVendor(int id) {
    try {
      return Optional.ofNullable(jdbcTemplate.queryForObject(
          """
          SELECT vendor_id, vendor_name, vendor_address
          FROM Vendors
          WHERE vendor_id = ?
          """,
          (rs, rowNum) -> new VendorResponse(
              rs.getInt("vendor_id"),
              rs.getString("vendor_name"),
              rs.getString("vendor_address")),
          id));
    } catch (EmptyResultDataAccessException ex) {
      return Optional.empty();
    }
  }

  private static String requiredString(Object value, String field) {
    if (value == null || value.toString().isBlank()) {
      throw new IllegalArgumentException(field + " is required");
    }
    return value.toString();
  }

  private static String optionalString(Object value) {
    return value == null || value.toString().isBlank() ? null : value.toString();
  }

  private static int requiredInt(Object value, String field) {
    if (value == null || value.toString().isBlank()) {
      throw new IllegalArgumentException(field + " is required");
    }
    return value instanceof Number number ? number.intValue() : Integer.parseInt(value.toString());
  }

  public record VendorRequest(Object vendor_id, String vendor_name, String vendor_address) {}

  public record VendorResponse(Integer vendor_id, String vendor_name, String vendor_address) {}
}
