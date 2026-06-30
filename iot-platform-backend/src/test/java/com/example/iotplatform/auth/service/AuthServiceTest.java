package com.example.iotplatform.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.example.iotplatform.auth.dto.LoginRequest;
import com.example.iotplatform.auth.dto.LoginResponse;
import com.example.iotplatform.auth.entity.SysUser;
import com.example.iotplatform.auth.mapper.SysUserMapper;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String PASSWORD_HASH =
            "$2b$10$w4URFEjbIXsqLKpaFzQpKe0gZIc9VtG7I.QTr6tt8iujjUaXIKL0.";

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    private SysUser enabledUser;

    @BeforeEach
    void setUp() {
        enabledUser = new SysUser();
        enabledUser.setId(1L);
        enabledUser.setUsername("admin");
        enabledUser.setPassword(PASSWORD_HASH);
        enabledUser.setNickname("平台管理员");
        enabledUser.setRole("admin");
        enabledUser.setEnabled(true);
    }

    @Test
    void loginReturnsTokenWhenCredentialsAreValid() {
        LoginRequest request = new LoginRequest();
        request.setUsername("admin");
        request.setPassword("admin123");

        when(sysUserMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(enabledUser);
        when(passwordEncoder.matches("admin123", PASSWORD_HASH)).thenReturn(true);
        when(sysUserMapper.update(eq(null), any(UpdateWrapper.class))).thenReturn(1);
        when(jwtTokenProvider.generateToken(1L, "admin", "admin")).thenReturn("jwt-token");
        when(jwtTokenProvider.getExpiresInSeconds()).thenReturn(7200L);

        LoginResponse response = authService.login(request);

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresIn()).isEqualTo(7200L);
        assertThat(response.getUser().getUsername()).isEqualTo("admin");
        verify(sysUserMapper).update(eq(null), any(UpdateWrapper.class));
    }

    @Test
    void loginFailsWhenUserDoesNotExist() {
        LoginRequest request = new LoginRequest();
        request.setUsername("unknown");
        request.setPassword("admin123");

        when(sysUserMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                    assertThat(businessException.getMessage()).isEqualTo("username or password is incorrect");
                });
    }

    @Test
    void loginFailsWhenPasswordIsWrong() {
        LoginRequest request = new LoginRequest();
        request.setUsername("admin");
        request.setPassword("wrong-password");

        when(sysUserMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(enabledUser);
        when(passwordEncoder.matches(eq("wrong-password"), eq(PASSWORD_HASH))).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                });
    }

    @Test
    void loginFailsWhenUserIsDisabled() {
        enabledUser.setEnabled(false);

        LoginRequest request = new LoginRequest();
        request.setUsername("admin");
        request.setPassword("admin123");

        when(sysUserMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(enabledUser);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                });
    }
}
