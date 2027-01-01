package com.notrevefc.store.member.security;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.member.Role;
import com.notrevefc.store.member.application.MemberErrorCode;
import com.notrevefc.store.member.security.MemberUserDetailsService.MemberUserDetails;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    private static final String PAYMENT_NOTIFICATIONS = "/api/payments/notifications";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityContextRepository securityContextRepository,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) throws Exception {
        return http
                // 결제 알림은 브라우저가 보내지 않고, 컨트롤러가 서명으로 확인한다.
                .csrf(csrf -> csrf.spa().ignoringRequestMatchers(PAYMENT_NOTIFICATIONS))
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                // 로그인 후 돌아갈 화면은 프론트엔드가 정한다. 켜 두면 로그인하지 않은 요청마다 세션이 생긴다.
                .requestCache(RequestCacheConfigurer::disable)
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                // 필터에서 생긴 오류도 컨트롤러와 같은 형식으로 응답한다.
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) -> exceptionResolver.resolveException(
                                request, response, null, new BusinessException(MemberErrorCode.LOGIN_REQUIRED)))
                        .accessDeniedHandler((request, response, exception) -> exceptionResolver.resolveException(
                                request, response, null, new BusinessException(MemberErrorCode.ACCESS_DENIED))))
                .authorizeHttpRequests(requests -> requests
                        // 서버 오류가 권한 오류로 바뀌어 보이지 않게 한다.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/members", "/api/auth/login", PAYMENT_NOTIFICATIONS)
                        .permitAll()
                        // 관리 포트에만 있는 주소다. 고객용 포트에서는 404로 응답한다.
                        .requestMatchers("/actuator/health/**", "/actuator/prometheus").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/products/**", "/images/**").permitAll()
                        // local이 아니면 springdoc이 꺼져 있어 404로 응답한다.
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/admin/**").hasRole(Role.ADMIN.name())
                        .anyRequest().authenticated())
                .build();
    }

    @Bean
    AuthenticationManager authenticationManager(MemberUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService) {

            @Override
            protected Authentication createSuccessAuthentication(Object principal, Authentication authentication,
                    UserDetails user) {
                return super.createSuccessAuthentication(((MemberUserDetails) user).loginMember(), authentication,
                        user);
            }
        };
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
