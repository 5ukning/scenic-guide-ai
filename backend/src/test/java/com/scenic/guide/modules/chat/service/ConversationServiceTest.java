package com.scenic.guide.modules.chat.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.chat.dto.ConversationUpdateRequest;
import com.scenic.guide.modules.chat.dto.VisitorConversationItem;
import com.scenic.guide.modules.chat.entity.Conversation;
import com.scenic.guide.modules.chat.mapper.ConversationMapper;
import com.scenic.guide.modules.chat.mapper.MessageMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ConversationServiceTest {

    private ConversationMapper conversationMapper;
    private MessageMapper messageMapper;
    private ConversationService conversationService;

    @BeforeEach
    void setUp() {
        conversationMapper = mock(ConversationMapper.class);
        messageMapper = mock(MessageMapper.class);
        conversationService = new ConversationService(conversationMapper, messageMapper);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("visitor01", null, List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private Conversation conversation(Long id, String visitorRef, int archived) {
        Conversation conversation = new Conversation();
        conversation.setId(id);
        conversation.setVisitorRef(visitorRef);
        conversation.setTitle("景区开放时间");
        conversation.setArchived(archived);
        conversation.setCreatedAt(LocalDateTime.now().minusHours(1));
        conversation.setUpdatedAt(LocalDateTime.now());
        return conversation;
    }

    @Test
    void listReturnsDerivedCountAndLastMessage() {
        when(conversationMapper.selectList(any())).thenReturn(List.of(conversation(7L, "visitor01", 0)));
        when(messageMapper.countByConversationIds(List.of(7L)))
                .thenReturn(List.of(new MessageMapper.ConversationMessageStat(7L, 4L)));
        when(messageMapper.lastMessageByConversationIds(List.of(7L)))
                .thenReturn(List.of(new MessageMapper.ConversationLastMessage(7L, "08:30 开放")));

        List<VisitorConversationItem> items = conversationService.list(null, null);

        assertEquals(1, items.size());
        assertEquals(4, items.get(0).getMessageCount());
        assertEquals("08:30 开放", items.get(0).getLastMessage());
        assertFalse(items.get(0).getArchived());
    }

    @Test
    void updateRenamesAndArchivesOwnConversation() {
        when(conversationMapper.selectById(7L)).thenReturn(conversation(7L, "visitor01", 0));
        when(messageMapper.selectCount(any())).thenReturn(4L);
        when(messageMapper.selectOne(any())).thenReturn(null);

        ConversationUpdateRequest request = new ConversationUpdateRequest();
        request.setTitle("  门票咨询  ");
        request.setArchived(true);

        VisitorConversationItem item = conversationService.update(7L, request);

        assertEquals("门票咨询", item.getTitle());
        assertTrue(item.getArchived());
        verify(conversationMapper).updateById(any(Conversation.class));
    }

    @Test
    void updateRejectsOthersConversation() {
        when(conversationMapper.selectById(7L)).thenReturn(conversation(7L, "visitor02", 0));

        ConversationUpdateRequest request = new ConversationUpdateRequest();
        request.setTitle("改名");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> conversationService.update(7L, request));

        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }

    @Test
    void deleteRemovesMessagesAndConversation() {
        when(conversationMapper.selectById(7L)).thenReturn(conversation(7L, "visitor01", 0));

        conversationService.delete(7L);

        verify(messageMapper).delete(any());
        verify(conversationMapper).deleteById(7L);
    }

    @Test
    void deleteRejectsMissingConversation() {
        when(conversationMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> conversationService.delete(99L));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
    }
}
