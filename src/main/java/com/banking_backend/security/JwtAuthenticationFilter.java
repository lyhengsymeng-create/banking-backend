package com.banking_backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filter នេះដំណើរការមុន Controller ណាមួយទាំងអស់ សម្រាប់ Request គ្រប់ប្រភេទ។
 * ជំហានការងារ (4 ជំហានសំខាន់):
 *   1. ដកយក Token ចេញពី Header "Authorization: Bearer <token>"
 *   2. ដកយក username ចេញពី Token នោះ
 *   3. ផ្ទុក User details ពី Database (តាមរយៈ CustomUserDetailsService)
 *   4. បើ Token valid — ដាក់ Authentication ចូល SecurityContext
 *      ដើម្បីឲ្យ Controller/Service ខាងក្រោមដឹងថា "នរណាកំពុង Login"
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        // បើគ្មាន Header ឬមិនចាប់ផ្តើមដោយ "Bearer " — អនុញ្ញាតឲ្យបន្តទៅ filter បន្ទាប់
        // (SecurityConfig នឹងសម្រេចថាតើ endpoint នេះត្រូវការ authentication ដែរឬទេ)
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String jwt = authHeader.substring(7); // កាត់ចេញពាក្យ "Bearer " (7 តួអក្សរ)
        final String username = jwtService.extractUsername(jwt);

        // ធ្វើតែពេលមាន username ស្រង់បាន ហើយ SecurityContext មិនទាន់មាន Authentication ស្រាប់
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {

            if (jwtService.isTokenValid(jwt)) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());

                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                // ចំណុចសំខាន់បំផុត — ចាប់ពីនេះទៅ Spring Security ចាត់ទុក Request នេះថា
                // "authenticated" រួចហើយ សម្រាប់រយៈពេលនៃ Request តែមួយនេះ
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }

        filterChain.doFilter(request, response);
    }
}