package com.example.aitoolkit.web;

import java.time.Instant;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Stand-in for the packages controller (T-013): same route, a body with a null and a timestamp. */
@RestController
@RequestMapping("/api/Packages")
class JsonRoutingTestController {

  record Input(String originWarehouse, String finalDestination) {}

  record Output(
      String originWarehouse,
      String finalDestination,
      String shipmentReference,
      Instant createdAt) {}

  private static Output answer(String origin, String destination) {
    return new Output(origin, destination, null, Instant.parse("2026-11-23T08:19:28.4887408Z"));
  }

  @GetMapping("/{id}")
  Output get(@PathVariable int id) {
    return answer("Hub " + id, "Hub B");
  }

  @PostMapping
  Output post(@RequestBody Input input) {
    return answer(input.originWarehouse(), input.finalDestination());
  }
}
