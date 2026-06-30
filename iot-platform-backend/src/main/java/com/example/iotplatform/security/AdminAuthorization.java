package com.example.iotplatform.security;

import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class AdminAuthorization {

    private AdminAuthorization() {
    }

    public static void requireAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser user)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "admin role required");
        }
        if (!"admin".equals(user.role())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "admin role required");
        }
    }
}
