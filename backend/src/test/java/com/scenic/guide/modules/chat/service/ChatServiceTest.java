package com.scenic.guide.modules.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scenic.guide.modules.chat.dto.ChatAnswerData;
import com.scenic.guide.modules.chat.dto.ChatRequest;
import com.scenic.guide.modules.chat.entity.Conversation;
import com.scenic.guide.modules.chat.entity.Message;
import com.scenic.guide.modules.chat.mapper.ConversationMapper;
import com.scenic.guide.modules.chat.mapper.KnowledgeSearchMapper;
import com.scenic.guide.modules.chat.mapper.MessageMapper;
import com.scenic.guide.modules.chat.mapper.SystemConfigMapper;
import com.scenic.guide.modules.chat.service.llm.LlmGateway;
import com.scenic.guide.modules.chat.service.llm.LlmResult;
import com.scenic.guide.modules.guide.service.GuideChatContextService;
import com.scenic.guide.modules.knowledge.mapper.FaqMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ChatService 单测：行进页「问一句」的分支与边界（F10 / T-V2-20）。
 *
 * <p>核心验收是「对话无法完成选入口 / 改路线 / 结束行程」：
 * 这里断言的是**回答只给数字或让他自己点按钮**，且整条链路没有任何写操作——
 * ChatService 依赖表里也没有 PlanService / TripService 这类能改数据的服务。</p>
 */
class ChatServiceTest {

    private ConversationMapper conversationMapper;
    private MessageMapper messageMapper;
    private SystemConfigMapper systemConfigMapper;
    private KnowledgeSearchMapper knowledgeSearchMapper;
    private FaqMapper faqMapper;
    private LlmGateway llmGateway;
    private GuideChatContextService guideChatContext;
    private ChatService chatService;

    @BeforeEach
    void setUp() {
        conversationMapper = mock(ConversationMapper.class);
        messageMapper = mock(MessageMapper.class);
        systemConfigMapper = mock(SystemConfigMapper.class);
        knowledgeSearchMapper = mock(KnowledgeSearchMapper.class);
        faqMapper = mock(FaqMapper.class);
        llmGateway = mock(LlmGateway.class);
        guideChatContext = mock(GuideChatContextService.class);
        chatService = new ChatService(conversationMapper, messageMapper, systemConfigMapper,
                knowledgeSearchMapper, faqMapper, llmGateway, new ObjectMapper(), guideChatContext);

        when(conversationMapper.insert(any(Conversation.class))).thenAnswer(invocation -> {
            Conversation conversation = invocation.getArgument(0);
            conversation.setId(88L);
            return 1;
        });
        when(faqMapper.selectList(any())).thenReturn(List.of());
        when(knowledgeSearchMapper.searchTop5(anyString())).thenReturn(List.of());
        // 本机 Ollama 未启动时的真实形态：网关降级
        when(llmGateway.generate(anyString(), anyString()))
                .thenReturn(new LlmResult("知识库中没有相关内容", "fallback", false));
    }

    private ChatRequest request(String question, Long tripId) {
        ChatRequest request = new ChatRequest();
        request.setQuestion(question);
        request.setTripId(tripId);
        return request;
    }

    private void withContext(String brief) {
        when(guideChatContext.context(eq(25L), any()))
                .thenReturn(new GuideChatContextService.Context(
                        "【当前行程】\n当前所在：万花屏\n", brief));
    }

    @Test
    void contextQuestionFallsBackToOnScreenNumbersWhenModelDown() {
        withContext("你现在在「万花屏」，剩余约 3.1 km、约 73 分钟");

        ChatAnswerData data = chatService.ask(request("还有多久能到？", 25L));

        assertTrue(data.getAnswer().contains("剩余约 3.1 km"), data.getAnswer());
        assertTrue(data.getAnswer().contains("以页面显示为准"));
    }

    @Test
    void actionRequestRefusedInsteadOfAnsweredWithNumbers() {
        withContext("你现在在「万花屏」，剩余约 3.1 km、约 73 分钟");

        ChatAnswerData data = chatService.ask(request("帮我改一条下山的路", 25L));

        assertTrue(data.getAnswer().contains("不能替你操作"), data.getAnswer());
        assertTrue(data.getAnswer().contains("改路线"), "要指出按钮在哪，而不是只说不行");
    }

    @Test
    void endTripPhraseAlsoTreatedAsAction() {
        withContext("你现在在「万花屏」，剩余约 3.1 km");

        ChatAnswerData data = chatService.ask(request("结束这次行程吧", 25L));

        assertTrue(data.getAnswer().contains("不能替你操作"), data.getAnswer());
    }

    @Test
    void withoutTripFallsBackToPlainAnswer() {
        ChatAnswerData data = chatService.ask(request("还有多久能到？", null));

        assertEquals("知识库中没有相关内容", data.getAnswer());
    }

    @Test
    void foreignTripContextIsIgnoredSilently() {
        // 上下文服务对别人的行程返回 null，问答照常走普通分支
        when(guideChatContext.context(any(), any())).thenReturn(null);

        ChatAnswerData data = chatService.ask(request("还有多久能到？", 99999L));

        assertEquals("知识库中没有相关内容", data.getAnswer());
        verify(guideChatContext).context(eq(99999L), any());
    }

    @Test
    void answerIsPersistedAsAssistantMessage() {
        withContext("你现在在「万花屏」");

        chatService.ask(request("还要多久", 25L));

        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
        verify(messageMapper, org.mockito.Mockito.times(2)).insert(captor.capture());
        List<Message> saved = captor.getAllValues();
        assertEquals("VISITOR", saved.get(0).getRole());
        assertEquals("ASSISTANT", saved.get(1).getRole());
        // 兜底回答不带来源标注，避免把无关知识片段挂上去
        assertFalse(saved.get(1).getSources().contains("chunkId"));
    }
}
