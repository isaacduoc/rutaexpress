package com.duoc.rutaexpress.kafkaadmin.controller;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.duoc.rutaexpress.kafkaadmin.dto.TopicRequests;
import com.duoc.rutaexpress.kafkaadmin.service.TopicService;

@RestController
@RequestMapping("/api/topics")
public class TopicController {
    private final TopicService service;
    public TopicController(TopicService service) { this.service = service; }
    @GetMapping public List<String> list() { return service.list(); }
    @GetMapping("/{name}") public Map<String, Object> detail(@PathVariable String name) { return service.detail(name); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> create(@RequestBody TopicRequests.Create request) {
        service.create(request); return Map.of("name", request.name(), "status", "created");
    }
    @PutMapping("/{name}/config") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void config(@PathVariable String name, @RequestBody TopicRequests.Configuration request) { service.updateConfig(name, request); }
    @PutMapping("/{name}/partitions") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void partitions(@PathVariable String name, @RequestBody TopicRequests.Partitions request) { service.increasePartitions(name, request.total()); }
    @DeleteMapping("/{name}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String name) { service.delete(name); }
}
