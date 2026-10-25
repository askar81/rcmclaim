package com.rcmclaim.intake.web;

import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.intake.domain.ClaimEntity;
import com.rcmclaim.intake.dto.ClaimDetailResponse;
import com.rcmclaim.intake.dto.ClaimSummaryResponse;
import com.rcmclaim.intake.kafka.ClaimRejectedException;
import com.rcmclaim.intake.mapper.ClaimEntityMapper;
import com.rcmclaim.intake.repository.ClaimRepository;
import com.rcmclaim.intake.service.ClaimIntakeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimRepository claimRepository;
    private final ClaimEntityMapper mapper;
    private final ClaimIntakeService claimIntakeService;

    public ClaimController(ClaimRepository claimRepository, ClaimEntityMapper mapper,
                            ClaimIntakeService claimIntakeService) {
        this.claimRepository = claimRepository;
        this.mapper = mapper;
        this.claimIntakeService = claimIntakeService;
    }

    @GetMapping("/{claimId}")
    public ClaimDetailResponse getClaim(@PathVariable String claimId) {
        ClaimEntity entity = claimRepository.findTopByClaimIdOrderByClaimVersionDesc(claimId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Claim not found: " + claimId));
        return mapper.toDetail(entity);
    }

    @GetMapping
    public List<ClaimSummaryResponse> listClaims(@RequestParam(required = false) ClaimStatus status) {
        List<ClaimEntity> entities = status == null ? claimRepository.findAll() : claimRepository.findByStatus(status);
        return entities.stream().map(mapper::toSummary).toList();
    }

    @PostMapping
    public ResponseEntity<Void> submitClaim(@Valid @RequestBody ClaimMessage claim) {
        claimIntakeService.processInboundClaim(claim);
        return ResponseEntity.accepted().build();
    }

    @ExceptionHandler(ClaimRejectedException.class)
    public ResponseEntity<Object> handleRejected(ClaimRejectedException e) {
        return ResponseEntity.unprocessableEntity().body(e.errors());
    }
}
