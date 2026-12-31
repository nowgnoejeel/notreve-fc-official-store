package com.notrevefc.store.member.web;

import com.notrevefc.store.member.LoginMember;
import com.notrevefc.store.member.application.MemberService;
import com.notrevefc.store.member.domain.Member;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/members")
class MemberController {

    private final MemberService memberService;

    MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SignUpResponse signUp(@Valid @RequestBody SignUpRequest request) {
        long id = memberService.signUp(request.email(), request.password(), request.name());
        return new SignUpResponse(id, request.email(), request.name());
    }

    @GetMapping("/me")
    MemberResponse me(@AuthenticationPrincipal LoginMember loginMember) {
        return MemberResponse.from(memberService.getLoginMember(loginMember.id()));
    }

    record SignUpRequest(
            @NotBlank(message = "Please enter your email address.")
            @Email(message = "Please enter a valid email address.")
            @Size(max = 254, message = "Email address must be 254 characters or fewer.")
            String email,

            @NotNull(message = "Please enter your password.")
            @Pattern(regexp = "[\\x21-\\x7E]{8,64}",
                    message = "Password must be 8 to 64 letters, numbers or symbols, with no spaces.")
            String password,

            @NotBlank(message = "Please enter your name.")
            @Size(max = 50, message = "Name must be 50 characters or fewer.")
            String name) {

        // 저장할 형식으로 바꾼 값을 검사한다. 앞뒤 공백은 오류가 아니다.
        SignUpRequest {
            email = email == null ? null : Member.normalizeEmail(email);
        }
    }

    record SignUpResponse(long id, String email, String name) {
    }
}
