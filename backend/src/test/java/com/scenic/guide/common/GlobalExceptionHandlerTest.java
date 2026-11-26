package com.scenic.guide.common;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void shouldReturnParamErrorForInvalidArgument() throws Exception {
        Method method = DummyController.class.getDeclaredMethod("submit", DummyRequest.class);
        MethodParameter parameter = new MethodParameter(method, 0);
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new DummyRequest(), "dummyRequest");
        bindingResult.rejectValue("name", "NotBlank", "不能为空");

        Result<Void> result = handler.handleValidationException(
                new MethodArgumentNotValidException(parameter, bindingResult));

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("name").contains("不能为空");
        assertThat(result.getData()).isNull();
    }

    @Test
    void shouldReturnParamErrorForMissingParameter() {
        Result<Void> result = handler.handleParamException(
                new MissingServletRequestParameterException("id", "Long"));

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo(ErrorCode.PARAM_ERROR.getMessage());
    }

    @Test
    void shouldReturnUnauthorizedForUnauthorizedBusinessException() {
        Result<Void> result = handler.handleBusinessException(
                new BusinessException(ErrorCode.UNAUTHORIZED));

        assertThat(result.getCode()).isEqualTo(401);
        assertThat(result.getMessage()).isEqualTo("未登录");
    }

    @Test
    void shouldReturnForbiddenForForbiddenBusinessException() {
        Result<Void> result = handler.handleBusinessException(
                new BusinessException(ErrorCode.FORBIDDEN));

        assertThat(result.getCode()).isEqualTo(403);
        assertThat(result.getMessage()).isEqualTo("无权限");
    }

    @Test
    void shouldReturnNotFoundForNotFoundBusinessException() {
        Result<Void> result = handler.handleBusinessException(
                new BusinessException(ErrorCode.NOT_FOUND));

        assertThat(result.getCode()).isEqualTo(404);
    }

    @Test
    void shouldReturnInternalErrorForUnknownException() {
        Result<Void> result = handler.handleException(new IllegalStateException("boom"));

        assertThat(result.getCode()).isEqualTo(500);
        assertThat(result.getMessage()).isEqualTo("服务内部错误");
    }

    private static class DummyController {
        @SuppressWarnings("unused")
        void submit(DummyRequest request) {
        }
    }

    private static class DummyRequest {
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
