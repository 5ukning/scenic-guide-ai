package com.scenic.guide.modules.chat.controller;

import com.scenic.guide.common.Result;
import com.scenic.guide.modules.chat.dto.ChatAnswerData;
import com.scenic.guide.modules.chat.dto.ChatRequest;
import com.scenic.guide.modules.chat.dto.ConversationUpdateRequest;
import com.scenic.guide.modules.chat.dto.MessageListData;
import com.scenic.guide.modules.chat.dto.VisitorConversationItem;
import com.scenic.guide.modules.chat.dto.WelcomeData;
import com.scenic.guide.modules.chat.service.ChatService;
import com.scenic.guide.modules.chat.service.ConversationService;
import jakarta.validation.Valid;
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

/**
 * 问答接口入口，对应 api.yaml 的 postChatMessage / getChatWelcome / listChatConversationMessages，
 * 以及游客端会话管理（列表 / 重命名 / 归档 / 删除）。
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final ConversationService conversationService;

    public ChatController(ChatService chatService, ConversationService conversationService) {
        this.chatService = chatService;
        this.conversationService = conversationService;
    }

    @PostMapping("/ask")
    public Result<ChatAnswerData> ask(@Valid @RequestBody ChatRequest request) {
        return Result.ok(chatService.ask(request));
    }

    @GetMapping("/welcome")
    public Result<WelcomeData> welcome() {
        return Result.ok(chatService.welcome());
    }

    @GetMapping("/conversations")
    public Result<List<VisitorConversationItem>> listConversations(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean archived) {
        return Result.ok(conversationService.list(keyword, archived));
    }

    @PutMapping("/conversations/{id}")
    public Result<VisitorConversationItem> updateConversation(
            @PathVariable Long id, @Valid @RequestBody ConversationUpdateRequest request) {
        return Result.ok(conversationService.update(id, request));
    }

    @DeleteMapping("/conversations/{id}")
    public Result<Void> deleteConversation(@PathVariable Long id) {
        conversationService.delete(id);
        return Result.ok();
    }

    @GetMapping("/conversations/{id}/messages")
    public Result<MessageListData> listMessages(@PathVariable Long id) {
        return Result.ok(chatService.listMessages(id));
    }
}
