package com.example.iotplatform.security;

import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdminAuthorizationTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void allowsAdminRole() {
        setAuthentication(new LoginUser(1L, "admin", "admin"));

        assertThatCode(AdminAuthorization::requireAdmin).doesNotThrowAnyException();
    }

    @Test
    void rejectsNonAdminRole() {
        setAuthentication(new LoginUser(2L, "viewer", "viewer"));

        assertThatThrownBy(AdminAuthorization::requireAdmin)
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void rejectsMissingAuthentication() {
        assertThatThrownBy(AdminAuthorization::requireAdmin)
                .isInstanceOf(BusinessException.class);
    }

    private void setAuthentication(LoginUser user) {
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                user,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.role()))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
