package com.example.iotplatform.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class CurrentUserResponse {

    private Long id;

    private String username;

    private String nickname;

    private String role;
}
