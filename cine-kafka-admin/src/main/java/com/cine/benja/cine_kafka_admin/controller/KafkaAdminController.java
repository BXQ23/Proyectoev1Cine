package com.cine.benja.cine_kafka_admin.controller;

import com.cine.benja.cine_kafka_admin.dto.ConfigRequest;
import com.cine.benja.cine_kafka_admin.dto.PartitionsRequest;
import com.cine.benja.cine_kafka_admin.dto.TopicRequest;
import com.cine.benja.cine_kafka_admin.service.KafkaTopicAdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
public class KafkaAdminController {
    private static final int DEFAULT_PARTITIONS = 3;
    private static final int DEFAULT_REPLICATION = 3;

    private final KafkaTopicAdminService service;

    public KafkaAdminController(KafkaTopicAdminService service) {
        this.service = service;
    }

    @GetMapping("/cluster")
    public Map<String, Object> cluster() {
        return service.cluster();
    }

    @GetMapping("/topics")
    public List<Map<String, Object>> topics() {
        return service.listTopics();
    }

    @GetMapping("/topics/{name}")
    public Map<String, Object> topic(@PathVariable String name, @RequestParam(defaultValue = "false") boolean all) {
        return service.describe(name, all);
    }

    @PostMapping("/topics")
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody TopicRequest request) {
        int partitions = request.partitions() == null ? DEFAULT_PARTITIONS : request.partitions();
        int replication = request.replicationFactor() == null ? DEFAULT_REPLICATION : request.replicationFactor();
        Map<String, Object> created = service.create(request.name(), partitions, replication, request.configs());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/topics/{name}/config")
    public Map<String, Object> updateConfig(@PathVariable String name, @Valid @RequestBody ConfigRequest request) {
        return service.updateConfigs(name, request.configs());
    }

    @PutMapping("/topics/{name}/partitions")
    public Map<String, Object> updatePartitions(@PathVariable String name, @Valid @RequestBody PartitionsRequest request) {
        return service.setPartitions(name, request.partitions());
    }

    @DeleteMapping("/topics/{name}")
    public ResponseEntity<Void> delete(@PathVariable String name) {
        service.delete(name);
        return ResponseEntity.noContent().build();
    }
}
