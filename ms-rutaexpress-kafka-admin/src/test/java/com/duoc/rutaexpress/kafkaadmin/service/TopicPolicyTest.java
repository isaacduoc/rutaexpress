package com.duoc.rutaexpress.kafkaadmin.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class TopicPolicyTest {
    @Test void permitsExamTopic() { assertDoesNotThrow(() -> TopicPolicy.checkWritable("eft.admin.prueba")); }
    @Test void protectsBusinessTopics() {
        assertThrows(ResponseStatusException.class, () -> TopicPolicy.checkWritable("shipments.events"));
        assertThrows(ResponseStatusException.class, () -> TopicPolicy.checkWritable("audit.timeline"));
        assertThrows(ResponseStatusException.class, () -> TopicPolicy.checkWritable("__consumer_offsets"));
        assertThrows(ResponseStatusException.class, () -> TopicPolicy.checkWritable(null));
    }
}
