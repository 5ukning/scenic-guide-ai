package com.scenic.guide.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorCodeTest {

    @Test
    void shouldMapErrorCodeToContractIntegers() {
        assertThat(ErrorCode.SUCCESS.getCode()).isZero();
        assertThat(ErrorCode.PARAM_ERROR.getCode()).isEqualTo(400);
        assertThat(ErrorCode.UNAUTHORIZED.getCode()).isEqualTo(401);
        assertThat(ErrorCode.FORBIDDEN.getCode()).isEqualTo(403);
        assertThat(ErrorCode.NOT_FOUND.getCode()).isEqualTo(404);
        assertThat(ErrorCode.INTERNAL_ERROR.getCode()).isEqualTo(500);
    }

    @Test
    void shouldResolveErrorCodeFromInteger() {
        assertThat(ErrorCode.fromCode(0)).isEqualTo(ErrorCode.SUCCESS);
        assertThat(ErrorCode.fromCode(400)).isEqualTo(ErrorCode.PARAM_ERROR);
        assertThat(ErrorCode.fromCode(401)).isEqualTo(ErrorCode.UNAUTHORIZED);
        assertThat(ErrorCode.fromCode(403)).isEqualTo(ErrorCode.FORBIDDEN);
        assertThat(ErrorCode.fromCode(404)).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(ErrorCode.fromCode(500)).isEqualTo(ErrorCode.INTERNAL_ERROR);
        assertThat(ErrorCode.fromCode(999)).isEqualTo(ErrorCode.INTERNAL_ERROR);
    }
}
