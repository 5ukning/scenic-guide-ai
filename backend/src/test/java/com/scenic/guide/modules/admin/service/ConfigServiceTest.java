package com.scenic.guide.modules.admin.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ConfigService 单测（T-V2-25）：欢迎页三项文案的兜底与 upsert、文档权限的全量替换与校验。
 */
class ConfigServiceTest {

    private DocumentPermissionMapper permissionMapper;
    private SystemConfigMapper systemConfigMapper;
    private KbDocumentMapper documentMapper;
    private ConfigService configService;

    @BeforeEach
    void setUp() {
        permissionMapper = mock(DocumentPermissionMapper.class);
        systemConfigMapper = mock(SystemConfigMapper.class);
        documentMapper = mock(KbDocumentMapper.class);
        configService = new ConfigService(permissionMapper, systemConfigMapper, documentMapper);
    }

    private DocumentPermissionUpdateRequest permissionRequest(Long documentId, String role, String permission) {
        DocumentPermissionUpdateRequest.PermissionRule rule = new DocumentPermissionUpdateRequest.PermissionRule();
        rule.setRole(role);
        rule.setPermission(permission);
        DocumentPermissionUpdateRequest request = new DocumentPermissionUpdateRequest();
        request.setDocumentId(documentId);
        request.setPermissions(List.of(rule));
        return request;
    }

    // ---------- 欢迎页三项文案 ----------

    @Test
    void welcomeDetailFallsBackToDefaultsWhenConfigMissing() {
        // 配置表为空（新库）：三项都必须给兜底文案，不能让欢迎页空白
        when(systemConfigMapper.selectById(any())).thenReturn(null);

        WelcomeDetailData data = configService.getWelcomeDetail();

        assertEquals("您好，请问有什么可以帮您？", data.getWelcomeMessage());
        assertEquals("选择感兴趣的主题，为你生成专属游览路线。", data.getFirstTip());
        assertEquals("AI 回答仅供参考，游玩信息以景区现场公告为准。", data.getDisclaimer());
    }

    @Test
    void welcomeDetailTreatsBlankValueAsMissing() {
        // 历史数据里存在写入空串的配置（后台清空输入框后保存），空值要按缺省处理
        SystemConfig blank = new SystemConfig();
        blank.setConfigKey("welcome_message");
        blank.setConfigValue("   ");
        blank.setUpdatedAt(LocalDateTime.of(2026, 12, 7, 9, 0));
        when(systemConfigMapper.selectById("welcome_message")).thenReturn(blank);
        when(systemConfigMapper.selectById("welcome_first_tip")).thenReturn(null);
        when(systemConfigMapper.selectById("welcome_disclaimer")).thenReturn(null);

        WelcomeDetailData data = configService.getWelcomeDetail();

        assertEquals("您好，请问有什么可以帮您？", data.getWelcomeMessage());
    }

    @Test
    void updateWelcomeDetailInsertsWhenAbsent() {
        when(systemConfigMapper.selectById(any())).thenReturn(null);
        WelcomeDetailRequest request = new WelcomeDetailRequest();
        request.setWelcomeMessage("欢迎来到梧桐山");
        request.setFirstTip("先选入口");
        request.setDisclaimer("以现场公告为准");

        configService.updateWelcomeDetail(request);

        // 三项都走插入分支
        verify(systemConfigMapper, times(3)).insert(any(SystemConfig.class));
        verify(systemConfigMapper, never()).updateById(any(SystemConfig.class));
    }

    @Test
    void updateWelcomeDetailUpdatesExistingRow() {
        SystemConfig existing = new SystemConfig();
        existing.setConfigKey("welcome_message");
        existing.setConfigValue("旧欢迎语");
        existing.setUpdatedAt(LocalDateTime.of(2026, 1, 1, 0, 0));
        when(systemConfigMapper.selectById("welcome_message")).thenReturn(existing);
        when(systemConfigMapper.selectById("welcome_first_tip")).thenReturn(null);
        when(systemConfigMapper.selectById("welcome_disclaimer")).thenReturn(null);
        WelcomeDetailRequest request = new WelcomeDetailRequest();
        request.setWelcomeMessage("新欢迎语");

        configService.updateWelcomeDetail(request);

        assertEquals("新欢迎语", existing.getConfigValue());
        verify(systemConfigMapper).updateById(existing);
    }

    @Test
    void updateWelcomeConfigReturnsSavedItem() {
        when(systemConfigMapper.selectById("welcome_message")).thenReturn(null);

        SystemConfigItem item = configService.updateWelcomeConfig("您好");

        assertEquals("welcome_message", item.getConfigKey());
        assertEquals("您好", item.getConfigValue());
        assertNotNull(item.getUpdatedAt());
    }

    @Test
    void getWelcomeConfigWithoutRowKeepsKeyAndFallbackText() {
        when(systemConfigMapper.selectById("welcome_message")).thenReturn(null);

        SystemConfigItem item = configService.getWelcomeConfig();

        // 兜底也要带 key，前端据此判断是「配置项」而不是「空对象」
        assertEquals("welcome_message", item.getConfigKey());
        assertEquals("您好，请问有什么可以帮您？", item.getConfigValue());
        assertNull(item.getUpdatedAt());
    }

    // ---------- 文档权限 ----------

    @Test
    void updatePermissionsRejectsUnknownDocument() {
        when(documentMapper.selectById(404L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> configService.updatePermissions(permissionRequest(404L, "VISITOR", "VIEW")));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
        verify(permissionMapper, never()).delete(any());
    }

    @Test
    void updatePermissionsRejectsIllegalPermissionTypeBeforeTouchingRows() {
        when(documentMapper.selectById(1L)).thenReturn(new KbDocument());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> configService.updatePermissions(permissionRequest(1L, "VISITOR", "WRITE")));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
        assertTrue(ex.getMessage().contains("WRITE"));
        // 校验失败绝不能先删旧规则：删完再报错会把线上权限清空
        verify(permissionMapper, never()).delete(any());
        verify(permissionMapper, never()).insert(any(DocumentPermission.class));
    }

    @Test
    void updatePermissionsReplacesRulesAndReturnsOwnList() {
        when(documentMapper.selectById(1L)).thenReturn(new KbDocument());
        DocumentPermission saved = new DocumentPermission();
        saved.setId(9L);
        saved.setDocumentId(1L);
        saved.setRole("VISITOR");
        saved.setPermission("VIEW");
        saved.setCreatedAt(LocalDateTime.of(2026, 12, 7, 10, 0));
        when(permissionMapper.selectList(any())).thenReturn(List.of(saved));

        List<DocumentPermissionItem> items =
                configService.updatePermissions(permissionRequest(1L, "VISITOR", "VIEW"));

        verify(permissionMapper).delete(any());
        verify(permissionMapper).insert(any(DocumentPermission.class));
        assertEquals(1, items.size());
        assertEquals("VISITOR", items.get(0).getRole());
        assertEquals("VIEW", items.get(0).getPermission());
    }

    @Test
    void updatePermissionsAcceptsEmptyRuleListAsClearAll() {
        // 清空规则是合法操作（改为「全员可见」以外的口径），不应报错
        when(documentMapper.selectById(1L)).thenReturn(new KbDocument());
        when(permissionMapper.selectList(any())).thenReturn(List.of());
        DocumentPermissionUpdateRequest request = new DocumentPermissionUpdateRequest();
        request.setDocumentId(1L);
        request.setPermissions(List.of());

        List<DocumentPermissionItem> items = configService.updatePermissions(request);

        assertTrue(items.isEmpty());
        verify(permissionMapper).delete(any());
        verify(permissionMapper, never()).insert(any(DocumentPermission.class));
    }

    @Test
    void listPermissionsMapsEveryRuleInIdOrder() {
        DocumentPermission first = new DocumentPermission();
        first.setId(1L);
        first.setDocumentId(2L);
        first.setRole("ADMIN");
        first.setPermission("EDIT");
        first.setCreatedAt(LocalDateTime.of(2026, 12, 7, 8, 0));
        when(permissionMapper.selectList(any())).thenReturn(List.of(first));

        List<DocumentPermissionItem> items = configService.listPermissions();

        assertEquals(1, items.size());
        assertEquals(2L, items.get(0).getDocumentId());
        assertEquals("EDIT", items.get(0).getPermission());
    }

    @Test
    void updatePermissionsChecksDocumentBeforeRules() {
        // 顺序很关键：先查文档存在性，再校验规则；文档不存在时不该走到 delete
        when(documentMapper.selectById(eq(7L))).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> configService.updatePermissions(permissionRequest(7L, "ADMIN", "EDIT")));

        verify(documentMapper).selectById(7L);
    }
}
