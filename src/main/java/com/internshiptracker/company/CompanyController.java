package com.internshiptracker.company;

import com.internshiptracker.company.dto.CompanyRequest;
import com.internshiptracker.company.dto.CompanyResponse;
import com.internshiptracker.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/companies")
@Tag(name = "Companies")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @GetMapping
    @Operation(summary = "List your companies (alphabetical)")
    public List<CompanyResponse> list(@AuthenticationPrincipal UserPrincipal principal) {
        return companyService.list(principal.getId());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one company")
    public CompanyResponse get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return companyService.get(principal.getId(), id);
    }

    @PostMapping
    @Operation(summary = "Add a company")
    public ResponseEntity<CompanyResponse> create(@AuthenticationPrincipal UserPrincipal principal,
                                                  @Valid @RequestBody CompanyRequest request) {
        CompanyResponse created = companyService.create(principal.getId(), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a company")
    public CompanyResponse update(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                  @Valid @RequestBody CompanyRequest request) {
        return companyService.update(principal.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a company (only if it has no applications)")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        companyService.delete(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
