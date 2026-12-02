package com.scenic.guide.modules.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.admin.dto.DocumentPermissionItem;
import com.scenic.guide.modules.admin.dto.DocumentPermissionUpdateRequest;
import com.scenic.guide.modules.admin.dto.SystemConfigItem;
import com.scenic.guide.modules.admin.dto.WelcomeDetailData;
import com.scenic.guide.modules.admin.dto.WelcomeDetailRequest;
import com.scenic.guide.modules.admin.entity.DocumentPermission;
import com.scenic.guide.modules.admin.mapper.DocumentPermissionMapper;
import com.scenic.guide.modules.chat.entity.SystemConfig;
import com.scenic.guide.modules.chat.mapper.SystemConfigMapper;
import com.scenic.guide.modules.knowledge.entity.KbDocument;
import com.scenic.guide.modules.knowledge.mapper.KbDocumentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 后台配置业务逻辑（M5）：知识库文档权限维护、欢迎语读写。
 */
@Service
public class ConfigService {

    private static final String WELCOME_CONFIG_KEY = "welcome_message";

    private static final String FIRST_TIP_CONFIG_KEY = "welcome_first_tip";

    private static final String DISCLAIMER_CONFIG_KEY = "welcome_disclaimer";

    /** 三项欢迎文案兜底值，与 ChatService.welcome 保持一致。 */
    private static final String DEFAULT_WELCOME = "您好，请问有什么可以帮您？";
    private static final String DEFAULT_FIRST_TIP = "选择感兴趣的主题，为你生成专属游览路线。";
    private static final String DEFAULT_DISCLAIMER = "AI 回答仅供参考，游玩信息以景区现场公告为准。";

    /** 权限类型合法值，与 api.yaml 枚举一致。 */
    private static final Set<String> PERMISSION_TYPES = Set.of("VIEW", "EDIT");

    private final DocumentPermissionMapper permissionMapper;
    private final SystemConfigMapper systemConfigMapper;
    private final KbDocumentMapper documentMapper;

    public ConfigService(DocumentPermissionMapper permissionMapper,
                         SystemConfigMapper systemConfigMapper,
                         KbDocumentMapper documentMapper) {
        this.permissionMapper = permissionMapper;
        this.systemConfigMapper = systemConfigMapper;
        this.documentMapper = documentMapper;
    }

    /** 查询全部文档权限规则。 */
    public List<DocumentPermissionItem> listPermissions() {
        return permissionMapper.selectList(
                        new LambdaQueryWrapper<DocumentPermission>().orderByAsc(DocumentPermission::getId))
                .stream().map(this::toItem).toList();
    }

    /** 按文档批量维护权限：全量替换该文档规则，返回该文档权限列表。 */
    @Transactional
    public List<DocumentPermissionItem> updatePermissions(DocumentPermissionUpdateRequest request) {
        Long documentId = request.getDocumentId();
        if (documentMapper.selectById(documentId) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "文档不存在");
        }
        for (DocumentPermissionUpdateRequest.PermissionRule rule : request.getPermissions()) {
            if (!PERMISSION_TYPES.contains(rule.getPermission())) {
                throw new BusinessException(ErrorCode.PARAM_ERROR, "权限类型不合法: " + rule.getPermission());
            }
        }
        permissionMapper.delete(
                new LambdaQueryWrapper<DocumentPermission>().eq(DocumentPermission::getDocumentId, documentId));
        LocalDateTime now = LocalDateTime.now();
        for (DocumentPermissionUpdateRequest.PermissionRule rule : request.getPermissions()) {
            DocumentPermission permission = new DocumentPermission();
            permission.setDocumentId(documentId);
            permission.setRole(rule.getRole());
            permission.setPermission(rule.getPermission());
            permission.setCreatedAt(now);
            permissionMapper.insert(permission);
        }
        return listPermissionsByDocument(documentId);
    }

    /** 读取欢迎语配置。 */
    public SystemConfigItem getWelcomeConfig() {
        SystemConfig config = systemConfigMapper.selectById(WELCOME_CONFIG_KEY);
        return toConfigItem(config, "您好，请问有什么可以帮您？");
    }

    /** 保存欢迎语配置：存在则更新，不存在则插入（upsert）。 */
    @Transactional
    public SystemConfigItem updateWelcomeConfig(String configValue) {
        LocalDateTime now = LocalDateTime.now();
        SystemConfig config = systemConfigMapper.selectById(WELCOME_CONFIG_KEY);
        if (config == null) {
            config = new SystemConfig();
            config.setConfigKey(WELCOME_CONFIG_KEY);
            config.setConfigValue(configValue);
            config.setUpdatedAt(now);
            systemConfigMapper.insert(config);
        } else {
            config.setConfigValue(configValue);
            config.setUpdatedAt(now);
            systemConfigMapper.updateById(config);
        }
        return toConfigItem(config, null);
    }

    // ---------- 欢迎页三项文案 ----------

    /** 读取欢迎页三项文案（欢迎语 / 首次提示 / 免责声明）。 */
    public WelcomeDetailData getWelcomeDetail() {
        return new WelcomeDetailData(
                configValue(WELCOME_CONFIG_KEY, DEFAULT_WELCOME),
                configValue(FIRST_TIP_CONFIG_KEY, DEFAULT_FIRST_TIP),
                configValue(DISCLAIMER_CONFIG_KEY, DEFAULT_DISCLAIMER));
    }

    /** 保存欢迎页三项文案，逐项 upsert。 */
    @Transactional
    public WelcomeDetailData updateWelcomeDetail(WelcomeDetailRequest request) {
        upsert(WELCOME_CONFIG_KEY, request.getWelcomeMessage());
        upsert(FIRST_TIP_CONFIG_KEY, request.getFirstTip());
        upsert(DISCLAIMER_CONFIG_KEY, request.getDisclaimer());
        return getWelcomeDetail();
    }

    private String configValue(String configKey, String fallback) {
        SystemConfig config = systemConfigMapper.selectById(configKey);
        return config == null || config.getConfigValue() == null || config.getConfigValue().isBlank()
                ? fallback
                : config.getConfigValue();
    }

    private void upsert(String configKey, String configValue) {
        LocalDateTime now = LocalDateTime.now();
        SystemConfig config = systemConfigMapper.selectById(configKey);
        if (config == null) {
            config = new SystemConfig();
            config.setConfigKey(configKey);
            config.setConfigValue(configValue);
            config.setUpdatedAt(now);
            systemConfigMapper.insert(config);
        } else {
            config.setConfigValue(configValue);
            config.setUpdatedAt(now);
            systemConfigMapper.updateById(config);
        }
    }

    // ---------- 内部逻辑 ----------

    private List<DocumentPermissionItem> listPermissionsByDocument(Long documentId) {
        return permissionMapper.selectList(
                        new LambdaQueryWrapper<DocumentPermission>()
                                .eq(DocumentPermission::getDocumentId, documentId)
                                .orderByAsc(DocumentPermission::getId))
                .stream().map(this::toItem).toList();
    }

    private DocumentPermissionItem toItem(DocumentPermission permission) {
        DocumentPermissionItem item = new DocumentPermissionItem();
        item.setId(permission.getId());
        item.setDocumentId(permission.getDocumentId());
        item.setRole(permission.getRole());
        item.setPermission(permission.getPermission());
        item.setCreatedAt(permission.getCreatedAt());
        return item;
    }

    private SystemConfigItem toConfigItem(SystemConfig config, String fallbackValue) {
        if (config == null) {
            return new SystemConfigItem(WELCOME_CONFIG_KEY, fallbackValue, null);
        }
        return new SystemConfigItem(config.getConfigKey(), config.getConfigValue(), config.getUpdatedAt());
    }
}
