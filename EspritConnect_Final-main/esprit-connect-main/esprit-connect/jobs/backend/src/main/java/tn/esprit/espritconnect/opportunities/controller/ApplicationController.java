package tn.esprit.espritconnect.opportunities.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.espritconnect.auth.security.UserPrincipal;
import tn.esprit.espritconnect.opportunities.dto.request.ApplicationCreateDTO;
import tn.esprit.espritconnect.opportunities.dto.request.ApplicationStatusUpdateDTO;
import tn.esprit.espritconnect.opportunities.dto.response.ApplicationDTO;
import tn.esprit.espritconnect.opportunities.service.ApplicationService;

@RestController
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService service;

    @PostMapping(value = "/opportunities/{id}/apply", consumes = "multipart/form-data")
    @PreAuthorize("hasAnyRole('STUDENT','ALUMNI')")
    public ResponseEntity<ApplicationDTO> apply(
            @PathVariable("id") Long opportunityId,
            @Valid @RequestPart("data") ApplicationCreateDTO dto,
            @RequestPart("cv") MultipartFile cv,
            @AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.apply(opportunityId, dto, cv, user.getId()));
    }

    @GetMapping("/me/applications")
    @PreAuthorize("hasAnyRole('STUDENT','ALUMNI')")
    public ResponseEntity<Page<ApplicationDTO>> myApplications(
            @AuthenticationPrincipal UserPrincipal user, Pageable pageable) {
        return ResponseEntity.ok(service.getMyApplications(user.getId(), pageable));
    }

    @GetMapping("/opportunities/{id}/applications")
    @PreAuthorize("hasAnyRole('RECRUITER','ALUMNI','ADMIN')")
    public ResponseEntity<Page<ApplicationDTO>> applicationsForOpportunity(
            @PathVariable("id") Long opportunityId,
            @AuthenticationPrincipal UserPrincipal user,
            Pageable pageable) {
        return ResponseEntity.ok(
            service.getApplicationsForOpportunity(opportunityId, user.getId(), pageable));
    }

    @PatchMapping("/applications/{id}/status")
    @PreAuthorize("hasAnyRole('RECRUITER','ALUMNI','ADMIN')")
    public ResponseEntity<ApplicationDTO> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationStatusUpdateDTO dto,
            @AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.ok(service.updateStatus(id, dto.getStatus(), user.getId()));
    }
}
