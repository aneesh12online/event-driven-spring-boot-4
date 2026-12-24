package com.tripdesk.ch10;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Chapter 12: what an operator needs. Protect these in a real system. */
@RestController
@RequestMapping("/admin/sagas")
class SagaAdminController {

    private final SagaRepository sagas;
    private final Orchestrator orchestrator;

    SagaAdminController(SagaRepository sagas, Orchestrator orchestrator) {
        this.sagas = sagas;
        this.orchestrator = orchestrator;
    }

    @GetMapping("/stuck")
    List<SagaInstance> stuck() {
        return sagas.overdue(Instant.now()).stream()
                .filter(s -> s.attempts() >= TimeoutScanner.MAX_ATTEMPTS)
                .toList();
    }

    @PostMapping("/{id}/retry")
    ResponseEntity<Void> retry(@PathVariable UUID id) {
        orchestrator.retry(id);
        return ResponseEntity.accepted().build();
    }
}
