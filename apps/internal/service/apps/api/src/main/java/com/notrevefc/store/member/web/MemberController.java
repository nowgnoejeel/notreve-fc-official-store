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
            @NotBlank(message = "이메일을 입력해 주세요.")
            @Email(message = "이메일 형식이 올바르지 않습니다.")
            @Size(max = 254, message = "이메일은 254자 이내로 입력해 주세요.")
            String email,

            @NotNull(message = "비밀번호를 입력해 주세요.")
            @Pattern(regexp = "[\\x21-\\x7E]{8,64}",
                    message = "비밀번호는 공백 없이 영문, 숫자, 특수문자로 8~64자를 입력해 주세요.")
            String password,

            @NotBlank(message = "이름을 입력해 주세요.")
            @Size(max = 50, message = "이름은 50자 이내로 입력해 주세요.")
            String name) {

        // 저장할 형식으로 바꾼 값을 검사한다. 앞뒤 공백은 오류가 아니다.
        SignUpRequest {
            email = email == null ? null : Member.normalizeEmail(email);
        }
    }

    record SignUpResponse(long id, String email, String name) {
    }
}
