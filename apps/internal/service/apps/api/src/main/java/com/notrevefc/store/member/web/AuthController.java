package com.notrevefc.store.member.web;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.member.LoginMember;
import com.notrevefc.store.member.application.MemberErrorCode;
import com.notrevefc.store.member.application.MemberService;
import com.notrevefc.store.member.domain.Member;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 로그아웃은 Spring Security 필터가 처리한다. */
@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final MemberService memberService;

    AuthController(AuthenticationManager authenticationManager, SecurityContextRepository securityContextRepository,
            MemberService memberService) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.memberService = memberService;
    }

    @PostMapping("/login")
    MemberResponse login(@Valid @RequestBody LoginRequest login, HttpServletRequest request,
            HttpServletResponse response) {
        Authentication authentication = authenticate(login);
        LoginMember loginMember = (LoginMember) authentication.getPrincipal();
        Member member = memberService.getLoginMember(loginMember.id());

        // 로그인 전에 알려진 세션 ID로 로그인한 세션을 가로채지 못하게 한다.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        return MemberResponse.from(member);
    }

    private Authentication authenticate(LoginRequest login) {
        try {
            return authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(login.email(), login.password()));
        } catch (BadCredentialsException exception) {
            throw new BusinessException(MemberErrorCode.LOGIN_FAILED);
        }
    }

    record LoginRequest(
            @NotBlank(message = "Please enter your email address.")
            String email,

            @NotBlank(message = "Please enter your password.")
            String password) {

        LoginRequest {
            email = email == null ? null : Member.normalizeEmail(email);
        }
    }
}
