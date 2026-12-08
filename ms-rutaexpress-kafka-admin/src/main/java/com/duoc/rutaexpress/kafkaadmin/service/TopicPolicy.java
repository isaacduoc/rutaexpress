package com.duoc.rutaexpress.kafkaadmin.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class TopicPolicy {
    private TopicPolicy() {}
    public static void checkWritable(String name) {
        if (name == null || !name.matches("eft\\.admin\\.[A-Za-z0-9_-]{1,60}")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Only topics named eft.admin.<name> may be modified");
        }
    }
}
