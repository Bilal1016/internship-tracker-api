package com.internshiptracker.application;

import com.internshiptracker.application.dto.ApplicationResponse;
import com.internshiptracker.application.dto.CreateApplicationRequest;
import com.internshiptracker.application.dto.StatusChangeResponse;
import com.internshiptracker.application.dto.StatusUpdateRequest;
import com.internshiptracker.application.dto.UpdateApplicationRequest;
import com.internshiptracker.common.PageResponse;
import com.internshiptracker.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/applications")
@Tag(name = "Applications")
public class JobApplicationController {

    private final JobApplicationService applicationService;

    public JobApplicationController(JobApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    @Operation(summary = "Search your applications with filters, paging and sorting",
            description = "Example: ?status=INTERVIEW&q=backend&page=0&size=20&sort=appliedDate,desc")
    public PageResponse<ApplicationResponse> search(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) Long companyId,
            @Parameter(description = "Matches job title or company name (case-insensitive)")
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate appliedFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate appliedTo,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        ApplicationFilter filter = new ApplicationFilter(status, companyId, query, appliedFrom, appliedTo);
        return applicationService.search(principal.getId(), filter, pageable);
    }

    @GetMapping("/follow-ups")
    @Operation(summary = "Active applications to follow up on (overdue or due within N days)")
    public List<ApplicationResponse> followUps(@AuthenticationPrincipal UserPrincipal principal,
                                               @RequestParam(defaultValue = "7") int days) {
        return applicationService.followUps(principal.getId(), days);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one application")
    public ApplicationResponse get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return applicationService.get(principal.getId(), id);
    }

    @PostMapping
    @Operation(summary = "Create an application")
    public ResponseEntity<ApplicationResponse> create(@AuthenticationPrincipal UserPrincipal principal,
                                                      @Valid @RequestBody CreateApplicationRequest request) {
        ApplicationResponse created = applicationService.create(principal.getId(), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an application's details (not its status)")
    public ApplicationResponse update(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                      @Valid @RequestBody UpdateApplicationRequest request) {
        return applicationService.update(principal.getId(), id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Move an application to a new status",
            description = "Only valid transitions are accepted (see allowedNextStatuses); every change is logged.")
    public ApplicationResponse changeStatus(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                            @Valid @RequestBody StatusUpdateRequest request) {
        return applicationService.changeStatus(principal.getId(), id, request);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Status change history of an application")
    public List<StatusChangeResponse> history(@AuthenticationPrincipal UserPrincipal principal,
                                              @PathVariable Long id) {
        return applicationService.history(principal.getId(), id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an application and its history")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        applicationService.delete(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
