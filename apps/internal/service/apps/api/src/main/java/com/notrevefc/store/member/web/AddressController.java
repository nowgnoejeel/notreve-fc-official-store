package com.notrevefc.store.member.web;

import java.util.List;

import com.notrevefc.store.member.AddressDetails;
import com.notrevefc.store.member.LoginMember;
import com.notrevefc.store.member.application.AddressService;
import com.notrevefc.store.member.application.AddressService.MemberAddress;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/members/me/addresses")
class AddressController {

    private final AddressService addressService;

    AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    List<AddressResponse> list(@AuthenticationPrincipal LoginMember loginMember) {
        return addressService.list(loginMember.id()).stream().map(AddressResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AddressResponse add(@AuthenticationPrincipal LoginMember loginMember, @Valid @RequestBody AddressRequest request) {
        return AddressResponse.from(addressService.add(loginMember.id(), request.toDetails()));
    }

    @PutMapping("/{id}")
    AddressResponse change(@AuthenticationPrincipal LoginMember loginMember, @PathVariable long id,
            @Valid @RequestBody AddressRequest request) {
        return AddressResponse.from(addressService.change(loginMember.id(), id, request.toDetails()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal LoginMember loginMember, @PathVariable long id) {
        addressService.delete(loginMember.id(), id);
    }

    @PutMapping("/{id}/default")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changeDefault(@AuthenticationPrincipal LoginMember loginMember, @PathVariable long id) {
        addressService.changeDefault(loginMember.id(), id);
    }

    record AddressRequest(
            @NotBlank(message = "받는 사람을 입력해 주세요.")
            @Size(max = 100, message = "받는 사람은 100자 이내로 입력해 주세요.")
            String recipient,

            @NotBlank(message = "전화번호를 입력해 주세요.")
            @Size(max = 30, message = "전화번호는 30자 이내로 입력해 주세요.")
            String phone,

            @CountryCode(message = "국가 코드는 GB, KR처럼 대문자 두 글자로 입력해 주세요.")
            String countryCode,

            @NotBlank(message = "주소를 입력해 주세요.")
            @Size(max = 255, message = "주소는 255자 이내로 입력해 주세요.")
            String address1,

            @Size(max = 255, message = "상세 주소는 255자 이내로 입력해 주세요.")
            String address2,

            @NotBlank(message = "도시를 입력해 주세요.")
            @Size(max = 100, message = "도시는 100자 이내로 입력해 주세요.")
            String city,

            @Size(max = 100, message = "주 또는 지역은 100자 이내로 입력해 주세요.")
            String state,

            @Size(max = 20, message = "우편번호는 20자 이내로 입력해 주세요.")
            String postalCode) {

        // 저장할 형식으로 바꾼 값을 검사한다. 앞뒤 공백은 오류가 아니다.
        AddressRequest {
            recipient = stripToNull(recipient);
            phone = stripToNull(phone);
            countryCode = stripToNull(countryCode);
            address1 = stripToNull(address1);
            address2 = stripToNull(address2);
            city = stripToNull(city);
            state = stripToNull(state);
            postalCode = stripToNull(postalCode);
        }

        private static String stripToNull(String value) {
            return value == null || value.isBlank() ? null : value.strip();
        }

        private AddressDetails toDetails() {
            return new AddressDetails(recipient, phone, countryCode, address1, address2, city, state, postalCode);
        }
    }

    record AddressResponse(long id, String recipient, String phone, String countryCode, String address1,
            @Nullable String address2, String city, @Nullable String state, @Nullable String postalCode,
            boolean isDefault) {

        private static AddressResponse from(MemberAddress address) {
            AddressDetails details = address.details();
            return new AddressResponse(address.id(), details.recipient(), details.phone(), details.countryCode(),
                    details.address1(), details.address2(), details.city(), details.state(), details.postalCode(),
                    address.isDefault());
        }
    }
}
