package com.example.aitoolkit.web;

import java.time.Clock;
import java.time.Instant;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Connectivity checks: the status of the API and a ping (F-005, F-006). */
@RestController
@RequestMapping("/api/Status")
class StatusController {

  record StatusResponse(String status, Instant timestamp, String version) {}

  record PingResponse(String message) {}

  private final Clock clock;

  StatusController(Clock clock) {
    this.clock = clock;
  }

  @GetMapping
  StatusResponse status() {
    return new StatusResponse("Running", clock.instant(), "1.0.0");
  }

  @GetMapping("/ping")
  PingResponse ping() {
    return new PingResponse("pong");
  }
}
