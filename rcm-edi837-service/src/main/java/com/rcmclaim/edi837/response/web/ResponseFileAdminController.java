package com.rcmclaim.edi837.response.web;

import com.rcmclaim.edi837.response.scheduler.InboundResponseFileJob;
import com.rcmclaim.edi837.response.service.ResponseFileStagingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Admin-only manual triggers for response-file ingestion, staging, and reprocessing. */
@RestController
@RequestMapping("/api/edi/response-files")
public class ResponseFileAdminController {

    private final InboundResponseFileJob inboundResponseFileJob;
    private final ResponseFileStagingService stagingService;

    public ResponseFileAdminController(InboundResponseFileJob inboundResponseFileJob,
                                        ResponseFileStagingService stagingService) {
        this.inboundResponseFileJob = inboundResponseFileJob;
        this.stagingService = stagingService;
    }

    /** Runs the same ingest-then-stage logic as the scheduled job, immediately. */
    @PostMapping("/run")
    public ResponseEntity<Map<String, Object>> runNow() {
        int staged = inboundResponseFileJob.runOnce();
        return ResponseEntity.ok(Map.of("filesStaged", staged));
    }

    /**
     * Forces a specific response file back to PENDING and re-stages it immediately,
     * regardless of its current status or retry count -- for deliberately reprocessing
     * a file (e.g. after a corrected re-send, or to recover from a bad staging write),
     * as opposed to the automatic retry the scheduled job already does for ordinary
     * FAILED files.
     */
    @PostMapping("/{id}/reprocess")
    public ResponseEntity<Map<String, Object>> reprocess(@PathVariable Long id) {
        boolean staged = stagingService.reprocessOne(id);
        return ResponseEntity.ok(Map.of("responseFileId", id, "staged", staged));
    }
}
