package com.notrevefc.store.member;

import com.notrevefc.store.member.application.AddressService;
import org.springframework.stereotype.Service;

/** 다른 모듈이 쓰는 배송지 기능. */
@Service
public class AddressBook {

    private final AddressService addressService;

    AddressBook(AddressService addressService) {
        this.addressService = addressService;
    }

    /** 다른 회원의 배송지는 없는 배송지로 다룬다. */
    public AddressDetails get(long memberId, long addressId) {
        return addressService.get(memberId, addressId);
    }
}
