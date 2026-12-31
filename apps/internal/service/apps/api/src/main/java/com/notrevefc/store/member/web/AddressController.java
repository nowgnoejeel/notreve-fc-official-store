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
            @NotBlank(message = "Please enter the recipient's name.")
            @Size(max = 100, message = "Recipient's name must be 100 characters or fewer.")
            String recipient,

            @NotBlank(message = "Please enter a phone number.")
            @Size(max = 30, message = "Phone number must be 30 characters or fewer.")
            String phone,

            @CountryCode(message = "Country code must be two capital letters, such as GB or KR.")
            String countryCode,

            @NotBlank(message = "Please enter the address.")
            @Size(max = 255, message = "Address line 1 must be 255 characters or fewer.")
            String address1,

            @Size(max = 255, message = "Address line 2 must be 255 characters or fewer.")
            String address2,

            @NotBlank(message = "Please enter the town or city.")
            @Size(max = 100, message = "Town or city must be 100 characters or fewer.")
            String city,

            @Size(max = 100, message = "State or region must be 100 characters or fewer.")
            String state,

            @Size(max = 20, message = "Postcode must be 20 characters or fewer.")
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
