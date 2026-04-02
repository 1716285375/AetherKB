package com.aetherkb.conversationservice.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Conversation Controller - 占位实现
 */
@RestController
@RequestMapping("/conversation")
public class ConversationController {

    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
