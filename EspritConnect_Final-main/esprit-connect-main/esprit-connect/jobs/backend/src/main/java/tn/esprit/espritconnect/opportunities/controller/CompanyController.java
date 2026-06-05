package tn.esprit.espritconnect.opportunities.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.espritconnect.opportunities.dto.request.CompanyCreateDTO;
import tn.esprit.espritconnect.opportunities.dto.response.CompanyDTO;
import tn.esprit.espritconnect.opportunities.service.CompanyService;

@RestController
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService service;

    @PostMapping("/companies")
    @PreAuthorize("hasAnyRole('RECRUITER','ADMIN')")
    public ResponseEntity<CompanyDTO> create(@Valid @RequestBody CompanyCreateDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(dto));
    }

    @GetMapping("/companies")
    public ResponseEntity<Page<CompanyDTO>> list(
            @RequestParam(required = false) Boolean verified,
            Pageable pageable) {
        if (verified != null) {
            return ResponseEntity.ok(service.listVerified(verified, pageable));
        }
        return ResponseEntity.ok(service.list(pageable));
    }

    @GetMapping("/companies/{id}")
    public ResponseEntity<CompanyDTO> getOne(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @PutMapping("/companies/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER','ADMIN')")
    public ResponseEntity<CompanyDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody CompanyCreateDTO dto) {
        return ResponseEntity.ok(service.update(id, dto));
    }

    @DeleteMapping("/companies/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/admin/companies/{id}/verify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CompanyDTO> verify(@PathVariable Long id) {
        return ResponseEntity.ok(service.verify(id));
    }
}
