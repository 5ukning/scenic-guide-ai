package com.scenic.guide.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResultTest {

    @Test
    void shouldReturnSuccessBody() {
        Result<String> result = Result.ok("data");

        assertThat(result.getCode()).isEqualTo(0);
        assertThat(result.getMessage()).isEqualTo("成功");
        assertThat(result.getData()).isEqualTo("data");
    }

    @Test
    void shouldReturnFailBodyWithGivenCode() {
        Result<Void> result = Result.fail(ErrorCode.UNAUTHORIZED);

        assertThat(result.getCode()).isEqualTo(401);
        assertThat(result.getMessage()).isEqualTo("未登录");
        assertThat(result.getData()).isNull();
    }
}
