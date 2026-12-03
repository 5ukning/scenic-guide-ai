package com.scenic.guide.modules.chat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.chat.dto.ChatAnswerData;
import com.scenic.guide.modules.chat.dto.ChatRequest;
import com.scenic.guide.modules.chat.dto.MessageItem;
import com.scenic.guide.modules.chat.dto.MessageListData;
import com.scenic.guide.modules.chat.dto.SourceRef;
import com.scenic.guide.modules.chat.dto.WelcomeData;
import com.scenic.guide.modules.chat.entity.Conversation;
import com.scenic.guide.modules.chat.entity.Message;
import com.scenic.guide.modules.chat.entity.SystemConfig;
import com.scenic.guide.modules.chat.mapper.ConversationMapper;
import com.scenic.guide.modules.chat.mapper.KnowledgeSearchMapper;
import com.scenic.guide.modules.chat.mapper.MessageMapper;
import com.scenic.guide.modules.chat.mapper.SystemConfigMapper;
import com.scenic.guide.modules.chat.service.llm.LlmGateway;
import com.scenic.guide.modules.chat.service.llm.LlmResult;
import com.scenic.guide.modules.knowledge.entity.Faq;
import com.scenic.guide.modules.knowledge.mapper.FaqMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 问答业务逻辑（M2）：
 * FAQ 命中直返 → 未命中走知识库检索（top5）拼 prompt 调大模型 → 带来源标注回答落库。
 * 知识库无命中走寒暄/引导分支（仍调大模型但严禁编造事实），模型不可用时返回固定文案。
 */
@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    /** 契约约定：无命中固定文案。 */
    private static final String NO_CONTENT_ANSWER = "知识库中没有相关内容";

    /** 契约约定：多轮上下文取最近 6 条消息。 */
    private static final int CONTEXT_MESSAGE_COUNT = 6;

    /** 深度讲解模式：放宽多轮上下文窗口，便于追问式讲解。 */
    private static final int DEEP_CONTEXT_MESSAGE_COUNT = 12;

    /** 问答模式：深度讲解。 */
    private static final String MODE_DEEP = "DEEP";

    /** 问答模式：强制知识库检索（跳过 FAQ 直返）。 */
    private static final String MODE_SEARCH = "SEARCH";

    /** 欢迎语配置键，对应 system_config.config_key。 */
    private static final String WELCOME_CONFIG_KEY = "welcome_message";

    /** 欢迎页「首次使用提示」配置键。 */
    private static final String FIRST_TIP_CONFIG_KEY = "welcome_first_tip";

    /** 欢迎页「免责声明」配置键。 */
    private static final String DISCLAIMER_CONFIG_KEY = "welcome_disclaimer";

    /** 三项欢迎文案的兜底值，配置缺失时返回。 */
    private static final String DEFAULT_WELCOME = "您好，请问有什么可以帮您？";
    private static final String DEFAULT_FIRST_TIP = "选择感兴趣的主题，为你生成专属游览路线。";
    private static final String DEFAULT_DISCLAIMER = "AI 回答仅供参考，游玩信息以景区现场公告为准。";

    /** FAQ 混合重叠系数命中阈值。 */
    private static final double FAQ_SIMILARITY_THRESHOLD = 0.3;

    private static final String SYSTEM_PROMPT = """
            你是深圳梧桐山风景区的智能导览客服。请严格遵守：
            1. 只依据下方【知识片段】和【历史对话】回答游客问题，不要编造事实。
            2. 回答简洁友好，控制在 200 字以内。
            3. 若知识片段与问题无关，直接回答"知识库中没有相关内容"。
            """;

    /** 知识库无命中时的寒暄提示词：允许友好回应，但严禁编造景区事实。 */
    private static final String SMALL_TALK_PROMPT = """
            你是深圳梧桐山风景区的智能导览客服。游客的这句话没有命中景区知识库，可能是问候、感谢、闲聊或与景区无关的问题。请严格遵守：
            1. 问候、感谢、告别等正常寒暄要友好简短地回应，并引导游客咨询景区相关问题（开放时间、门票、路线推荐、景点介绍等）。
            2. 严禁编造任何景区事实（时间、价格、地点、设施等）；游客询问景区事实而知识库未命中时，说明暂未收录该信息并建议换个问法。
            3. 回答控制在 100 字以内。
            """;

    private final ConversationMapper conversationMapper;
    private final MessageMapper messageMapper;
    private final SystemConfigMapper systemConfigMapper;
    private final KnowledgeSearchMapper knowledgeSearchMapper;
    private final FaqMapper faqMapper;
    private final LlmGateway llmGateway;
    private final ObjectMapper objectMapper;

    public ChatService(ConversationMapper conversationMapper, MessageMapper messageMapper,
                       SystemConfigMapper systemConfigMapper, KnowledgeSearchMapper knowledgeSearchMapper,
                       FaqMapper faqMapper, LlmGateway llmGateway, ObjectMapper objectMapper) {
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
        this.systemConfigMapper = systemConfigMapper;
        this.knowledgeSearchMapper = knowledgeSearchMapper;
        this.faqMapper = faqMapper;
        this.llmGateway = llmGateway;
        this.objectMapper = objectMapper;
    }

    /** 提问并获取带来源标注的回答，对应 api.yaml postChatMessage。 */
    @Transactional
    public ChatAnswerData ask(ChatRequest request) {
        String question = request.getQuestion().strip();
        String mode = request.getMode() == null ? "" : request.getMode().strip().toUpperCase();
        Conversation conversation = resolveConversation(request.getConversationId(), question);

        LocalDateTime now = LocalDateTime.now();
        saveMessage(conversation.getId(), "VISITOR", question, null, now);

        // 1. FAQ 命中：直接返回，不走大模型；SEARCH 模式跳过，强制走知识库检索
        Faq faqHit = MODE_SEARCH.equals(mode) ? null : matchFaq(question);
        if (faqHit != null) {
            List<SourceRef> sources = List.of(SourceRef.ofFaq(faqHit.getQuestion(), faqHit.getAnswer()));
            saveMessage(conversation.getId(), "ASSISTANT", faqHit.getAnswer(), toJson(sources), now);
            touchConversation(conversation, now);
            return new ChatAnswerData(conversation.getId(), faqHit.getAnswer(), sources);
        }

        // 2. 知识库检索 top5；无命中时不再直接兜底，改为调大模型走寒暄/引导分支
        List<KnowledgeSearchMapper.ChunkHit> hits = knowledgeSearchMapper.searchTop5(question);
        if (hits.isEmpty()) {
            LlmResult smallTalk = llmGateway.generate(SMALL_TALK_PROMPT, question);
            String answer = smallTalk.success() ? smallTalk.content() : NO_CONTENT_ANSWER;
            saveMessage(conversation.getId(), "ASSISTANT", answer, toJson(List.of()), now);
            touchConversation(conversation, now);
            return new ChatAnswerData(conversation.getId(), answer, List.of());
        }

        // 3. 拼 prompt（知识片段 + 最近若干条上下文）调大模型
        int contextCount = MODE_DEEP.equals(mode) ? DEEP_CONTEXT_MESSAGE_COUNT : CONTEXT_MESSAGE_COUNT;
        String prompt = buildPrompt(question, hits, recentMessages(conversation.getId(), contextCount));
        LlmResult result = llmGateway.generate(SYSTEM_PROMPT, prompt);
        List<SourceRef> sources = hits.stream()
                .map(hit -> new SourceRef(hit.chunkId(), hit.documentTitle(), hit.source(), hit.content()))
                .toList();
        // 模型降级时回答为兜底文案，不带来源标注
        List<SourceRef> answerSources = result.success() ? sources : List.of();
        saveMessage(conversation.getId(), "ASSISTANT", result.content(), toJson(answerSources), now);
        touchConversation(conversation, now);
        return new ChatAnswerData(conversation.getId(), result.content(), answerSources);
    }

    /** 获取欢迎页文案（欢迎语 / 首次提示 / 免责声明），对应 api.yaml getChatWelcome。 */
    public WelcomeData welcome() {
        return new WelcomeData(
                configValue(WELCOME_CONFIG_KEY, DEFAULT_WELCOME),
                configValue(FIRST_TIP_CONFIG_KEY, DEFAULT_FIRST_TIP),
                configValue(DISCLAIMER_CONFIG_KEY, DEFAULT_DISCLAIMER));
    }

    /** 读取单个系统配置项，空值按兜底文案返回。 */
    private String configValue(String configKey, String fallback) {
        SystemConfig config = systemConfigMapper.selectById(configKey);
        return config == null || !StringUtils.hasText(config.getConfigValue())
                ? fallback
                : config.getConfigValue();
    }

    /** 游客查看自身会话消息（时间正序），查询他人会话返回 403。 */
    public MessageListData listMessages(Long conversationId) {
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "会话不存在");
        }
        String currentUser = currentUsername();
        if (currentUser != null && !currentUser.equals(conversation.getVisitorRef())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权查看他人会话");
        }
        List<Message> messages = messageMapper.selectList(
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getConversationId, conversationId)
                        .orderByAsc(Message::getId));
        List<MessageItem> records = messages.stream().map(this::toItem).toList();
        return new MessageListData(conversationId, records);
    }

    // ---------- 内部逻辑 ----------

    private Conversation resolveConversation(Long conversationId, String question) {
        if (conversationId == null) {
            LocalDateTime now = LocalDateTime.now();
            Conversation conversation = new Conversation();
            conversation.setVisitorRef(currentUsername());
            conversation.setTitle(question.length() > 200 ? question.substring(0, 200) : question);
            conversation.setArchived(0);
            conversation.setCreatedAt(now);
            conversation.setUpdatedAt(now);
            conversationMapper.insert(conversation);
            return conversation;
        }
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "会话不存在");
        }
        String currentUser = currentUsername();
        if (currentUser != null && !currentUser.equals(conversation.getVisitorRef())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权使用他人会话");
        }
        return conversation;
    }

    /**
     * FAQ 匹配：unigram + bigram 混合重叠系数（交集 / 较短方规模），取最高分且超过阈值。
     * 用户提问通常比 FAQ 原句长，纯 Jaccard 天然偏低，故按较短方归一化。
     */
    private Faq matchFaq(String question) {
        List<Faq> faqs = faqMapper.selectList(
                new LambdaQueryWrapper<Faq>().eq(Faq::getEnabled, 1));
        Set<String> questionUnigrams = unigrams(question);
        Set<String> questionBigrams = bigrams(question);
        Faq best = null;
        double bestScore = 0;
        for (Faq faq : faqs) {
            Set<String> uni = unigrams(faq.getQuestion());
            Set<String> bi = bigrams(faq.getQuestion());
            int uniOverlap = overlap(questionUnigrams, uni);
            int biOverlap = overlap(questionBigrams, bi);
            double denominator = Math.min(questionUnigrams.size(), uni.size())
                    + Math.min(questionBigrams.size(), bi.size());
            if (denominator == 0) {
                continue;
            }
            double score = (uniOverlap + biOverlap) / denominator;
            if (score > bestScore) {
                bestScore = score;
                best = faq;
            }
        }
        return bestScore >= FAQ_SIMILARITY_THRESHOLD ? best : null;
    }

    private Set<String> unigrams(String text) {
        Set<String> grams = new HashSet<>();
        String normalized = text.replaceAll("\\s+", "");
        for (int i = 0; i < normalized.length(); i++) {
            grams.add(normalized.substring(i, i + 1));
        }
        return grams;
    }

    private int overlap(Set<String> a, Set<String> b) {
        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);
        return intersection.size();
    }

    private Set<String> bigrams(String text) {
        Set<String> grams = new HashSet<>();
        String normalized = text.replaceAll("\\s+", "");
        for (int i = 0; i + 1 < normalized.length(); i++) {
            grams.add(normalized.substring(i, i + 2));
        }
        if (normalized.length() == 1) {
            grams.add(normalized);
        }
        return grams;
    }

    private List<Message> recentMessages(Long conversationId, int limit) {
        List<Message> all = messageMapper.selectList(
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getConversationId, conversationId)
                        .orderByDesc(Message::getId)
                        .last("LIMIT " + limit));
        List<Message> ordered = new ArrayList<>(all);
        Collections.reverse(ordered);
        return ordered;
    }

    private String buildPrompt(String question, List<KnowledgeSearchMapper.ChunkHit> hits, List<Message> context) {
        StringBuilder sb = new StringBuilder("【知识片段】\n");
        for (int i = 0; i < hits.size(); i++) {
            KnowledgeSearchMapper.ChunkHit hit = hits.get(i);
            sb.append(i + 1).append(". （").append(hit.source()).append("）")
                    .append(hit.content()).append('\n');
        }
        if (!context.isEmpty()) {
            sb.append("\n【历史对话】\n");
            for (Message message : context) {
                String role = "VISITOR".equals(message.getRole()) ? "游客" : "客服";
                sb.append(role).append("：").append(message.getContent()).append('\n');
            }
        }
        sb.append("\n【游客问题】\n").append(question);
        return sb.toString();
    }

    private void saveMessage(Long conversationId, String role, String content, String sources, LocalDateTime now) {
        Message message = new Message();
        message.setConversationId(conversationId);
        message.setRole(role);
        message.setContent(content);
        message.setSources(sources);
        message.setCreatedAt(now);
        messageMapper.insert(message);
    }

    private void touchConversation(Conversation conversation, LocalDateTime now) {
        conversation.setUpdatedAt(now);
        conversationMapper.updateById(conversation);
    }

    private String toJson(List<SourceRef> sources) {
        try {
            return objectMapper.writeValueAsString(sources);
        } catch (Exception e) {
            log.warn("序列化 sources 失败", e);
            return "[]";
        }
    }

    private List<SourceRef> parseSources(String json) {
        if (!StringUtils.hasText(json)) {
            return null;
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<SourceRef>>() {
            });
        } catch (Exception e) {
            log.warn("解析 sources 失败: {}", json);
            return null;
        }
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? null : authentication.getName();
    }

    private MessageItem toItem(Message message) {
        MessageItem item = new MessageItem();
        item.setId(message.getId());
        item.setConversationId(message.getConversationId());
        item.setRole(message.getRole());
        item.setContent(message.getContent());
        item.setSources(parseSources(message.getSources()));
        item.setCreatedAt(message.getCreatedAt());
        return item;
    }
}
