package com.rcmclaim.edi837.web;

import com.rcmclaim.edi837.scheduler.Edi837BatchScheduler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Admin-only manual trigger that runs the same batch logic as the scheduled job. */
@RestController
@RequestMapping("/api/edi/837")
public class Edi837AdminController {

    private final Edi837BatchScheduler scheduler;

    public Edi837AdminController(Edi837BatchScheduler scheduler) {
        this.scheduler = scheduler;
    }

    @PostMapping("/run")
    public ResponseEntity<Map<String, Object>> runNow() {
        int processed = scheduler.runBatch();
        return ResponseEntity.ok(Map.of("claimsProcessed", processed));
    }
}
