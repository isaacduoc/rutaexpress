package com.duoc.rutaexpress.kafkaadmin.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.errors.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import com.duoc.rutaexpress.kafkaadmin.dto.TopicRequests;

@Service
public class TopicService {
    private final Admin admin;
    public TopicService(Admin admin) { this.admin = admin; }

    public List<String> list() {
        return await(admin.listTopics(new ListTopicsOptions().listInternal(false)).names())
            .stream().sorted().toList();
    }

    public Map<String, Object> detail(String name) {
        if (name.startsWith("__")) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Internal topic");
        var description = await(admin.describeTopics(List.of(name)).allTopicNames()).get(name);
        var resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
        var config = await(admin.describeConfigs(List.of(resource)).all()).get(resource);
        var selected = new TreeMap<String, String>();
        for (String key : List.of("retention.ms", "retention.bytes", "cleanup.policy")) {
            var entry = config.get(key);
            if (entry != null && entry.value() != null) selected.put(key, entry.value());
        }
        var partitions = description.partitions().stream().map(p -> Map.of(
            "partition", p.partition(),
            "leader", p.leader() == null ? -1 : p.leader().id(),
            "replicas", p.replicas().stream().map(Node::id).toList(),
            "isr", p.isr().stream().map(Node::id).toList())).toList();
        return Map.of("name", name, "partitionCount", partitions.size(),
            "partitions", partitions, "configuration", selected);
    }

    public void create(TopicRequests.Create request) {
        TopicPolicy.checkWritable(request.name());
        if (request.partitions() < 1 || request.partitions() > 24 || request.replicationFactor() < 1 || request.replicationFactor() > 3)
            throw bad("Partitions must be 1-24 and replication factor 1-3");
        var topic = new NewTopic(request.name(), request.partitions(), request.replicationFactor());
        await(admin.createTopics(List.of(topic)).all());
    }

    public void updateConfig(String name, TopicRequests.Configuration request) {
        TopicPolicy.checkWritable(name);
        var ops = new ArrayList<AlterConfigOp>();
        if (request.retentionMs() != null) {
            if (request.retentionMs() < -1) throw bad("Invalid retentionMs");
            ops.add(set("retention.ms", request.retentionMs().toString()));
        }
        if (request.retentionBytes() != null) {
            if (request.retentionBytes() < -1) throw bad("Invalid retentionBytes");
            ops.add(set("retention.bytes", request.retentionBytes().toString()));
        }
        if (request.cleanupPolicy() != null) {
            if (!List.of("delete", "compact", "compact,delete", "delete,compact").contains(request.cleanupPolicy()))
                throw bad("Invalid cleanupPolicy");
            ops.add(set("cleanup.policy", request.cleanupPolicy()));
        }
        if (ops.isEmpty()) throw bad("Provide at least one configuration value");
        var resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
        await(admin.incrementalAlterConfigs(Map.of(resource, ops)).all());
    }

    public void increasePartitions(String name, int total) {
        TopicPolicy.checkWritable(name);
        var description = await(admin.describeTopics(List.of(name)).allTopicNames()).get(name);
        if (total <= description.partitions().size() || total > 24)
            throw bad("New total must exceed the current partition count and be at most 24");
        await(admin.createPartitions(Map.of(name, NewPartitions.increaseTo(total))).all());
    }

    public void delete(String name) {
        TopicPolicy.checkWritable(name);
        await(admin.deleteTopics(List.of(name)).all());
    }

    private static AlterConfigOp set(String key, String value) {
        return new AlterConfigOp(new ConfigEntry(key, value), AlterConfigOp.OpType.SET);
    }
    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
    private static <T> T await(KafkaFuture<T> future) {
        try {
            return future.get(12, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Operation interrupted", ex);
        } catch (java.util.concurrent.TimeoutException ex) {
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Kafka did not respond in time", ex);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause();
            HttpStatus status = HttpStatus.BAD_GATEWAY;
            if (cause instanceof UnknownTopicOrPartitionException) status = HttpStatus.NOT_FOUND;
            else if (cause instanceof TopicExistsException) status = HttpStatus.CONFLICT;
            else if (cause instanceof AuthorizationException) status = HttpStatus.FORBIDDEN;
            else if (cause instanceof org.apache.kafka.common.errors.TimeoutException) status = HttpStatus.GATEWAY_TIMEOUT;
            else if (cause instanceof InvalidTopicException || cause instanceof InvalidConfigurationException
                || cause instanceof InvalidPartitionsException || cause instanceof InvalidReplicationFactorException
                || cause instanceof InvalidRequestException) status = HttpStatus.BAD_REQUEST;
            throw new ResponseStatusException(status, "Kafka: " + cause.getClass().getSimpleName(), cause);
        }
    }
}
