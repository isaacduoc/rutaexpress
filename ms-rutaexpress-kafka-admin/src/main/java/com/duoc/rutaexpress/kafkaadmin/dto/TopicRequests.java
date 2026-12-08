package com.duoc.rutaexpress.kafkaadmin.dto;

public final class TopicRequests {
    private TopicRequests() {}
    public record Create(String name, int partitions, short replicationFactor) {}
    public record Configuration(Long retentionMs, Long retentionBytes, String cleanupPolicy) {}
    public record Partitions(int total) {}
}
