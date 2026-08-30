package com.banking_backend.util;
import org.springframework.security.core.context.SecurityContextHolder;
public class SecurityUtils {
    private SecurityUtils(){

    }
    public static String getCurrentUserName(){
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
