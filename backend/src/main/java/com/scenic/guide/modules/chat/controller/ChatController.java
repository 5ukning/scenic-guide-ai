package com.scenic.guide.modules.chat.controller;

import com.scenic.guide.common.Result;
import com.scenic.guide.modules.chat.dto.ChatAnswerData;
import com.scenic.guide.modules.chat.dto.ChatRequest;
import com.scenic.guide.modules.chat.dto.MessageListData;
import com.scenic.guide.modules.chat.dto.WelcomeData;
import com.scenic.guide.modules.chat.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 问答接口入口，对应 api.yaml 的 postChatMessage / getChatWelcome / listChatConversationMessages。
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/ask")
    public Result<ChatAnswerData> ask(@Valid @RequestBody ChatRequest request) {
        return Result.ok(chatService.ask(request));
    }

    @GetMapping("/welcome")
    public Result<WelcomeData> welcome() {
        return Result.ok(chatService.welcome());
    }

    @GetMapping("/conversations/{id}/messages")
    public Result<MessageListData> listMessages(@PathVariable Long id) {
        return Result.ok(chatService.listMessages(id));
    }
}
