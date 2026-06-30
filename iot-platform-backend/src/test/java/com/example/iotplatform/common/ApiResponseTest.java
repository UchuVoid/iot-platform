package com.example.iotplatform.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApiResponseTest {

    @Test
    void successWrapsDataWithSuccessCode() {
        ApiResponse<String> response = ApiResponse.success("ok");

        assertThat(response.getCode()).isEqualTo(200);
        assertThat(response.getMessage()).isEqualTo("success");
        assertThat(response.getData()).isEqualTo("ok");
    }

    @Test
    void successWithoutDataUsesNullData() {
        ApiResponse<Void> response = ApiResponse.success();

        assertThat(response.getCode()).isEqualTo(200);
        assertThat(response.getMessage()).isEqualTo("success");
        assertThat(response.getData()).isNull();
    }

    @Test
    void errorFromCodeUsesDefaultMessage() {
        ApiResponse<Void> response = ApiResponse.error(ErrorCode.NOT_FOUND);

        assertThat(response.getCode()).isEqualTo(404);
        assertThat(response.getMessage()).isEqualTo("not found");
        assertThat(response.getData()).isNull();
    }

    @Test
    void customErrorUsesGivenCodeAndMessage() {
        ApiResponse<Void> response = ApiResponse.error(409, "device already exists");

        assertThat(response.getCode()).isEqualTo(409);
        assertThat(response.getMessage()).isEqualTo("device already exists");
        assertThat(response.getData()).isNull();
    }
}
