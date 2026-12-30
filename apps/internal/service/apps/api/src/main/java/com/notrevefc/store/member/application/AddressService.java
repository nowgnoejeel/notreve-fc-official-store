package com.notrevefc.store.member.application;

import java.util.List;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.member.AddressDetails;
import com.notrevefc.store.member.domain.Address;
import com.notrevefc.store.member.domain.AddressRepository;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 배송지를 바꿀 때는 회원 행을 먼저 잠가 개수 제한과 기본 배송지가 동시 요청에도 맞게 한다. */
@Service
public class AddressService {

    private static final int MAX_ADDRESSES = 10;

    private final MemberRepository members;
    private final AddressRepository addresses;

    AddressService(MemberRepository members, AddressRepository addresses) {
        this.members = members;
        this.addresses = addresses;
    }

    /** 추가한 순서로 반환한다. */
    @Transactional(readOnly = true)
    public List<MemberAddress> list(long memberId) {
        Member member = members.findById(memberId).orElseThrow(AddressService::loginRequired);
        return addresses.findByMemberIdOrderById(memberId).stream()
                .map(address -> MemberAddress.of(member, address))
                .toList();
    }

    @Transactional(readOnly = true)
    public AddressDetails get(long memberId, long addressId) {
        return getAddress(memberId, addressId).getDetails();
    }

    @Transactional
    public MemberAddress add(long memberId, AddressDetails details) {
        Member member = lockMember(memberId);
        if (addresses.countByMemberId(memberId) >= MAX_ADDRESSES) {
            throw new BusinessException(MemberErrorCode.ADDRESS_LIMIT_EXCEEDED);
        }
        Address address = addresses.save(new Address(memberId, details));
        if (member.getDefaultAddressId() == null) {
            member.changeDefaultAddress(address.getId());
        }
        return MemberAddress.of(member, address);
    }

    @Transactional
    public MemberAddress change(long memberId, long addressId, AddressDetails details) {
        Member member = lockMember(memberId);
        Address address = getAddress(memberId, addressId);
        address.change(details);
        return MemberAddress.of(member, address);
    }

    /** 기본 배송지를 지우면 남은 배송지 중 최근에 추가한 것이 기본이 된다. */
    @Transactional
    public void delete(long memberId, long addressId) {
        Member member = lockMember(memberId);
        Address address = getAddress(memberId, addressId);
        if (member.isDefaultAddress(addressId)) {
            member.changeDefaultAddress(addresses.findFirstByMemberIdAndIdNotOrderByIdDesc(memberId, addressId)
                    .map(Address::getId)
                    .orElse(null));
        }
        addresses.delete(address);
    }

    @Transactional
    public void changeDefault(long memberId, long addressId) {
        Member member = lockMember(memberId);
        member.changeDefaultAddress(getAddress(memberId, addressId).getId());
    }

    private Member lockMember(long memberId) {
        return members.findByIdForUpdate(memberId).orElseThrow(AddressService::loginRequired);
    }

    /** 다른 회원의 배송지는 존재 여부를 알리지 않고 없는 배송지로 다룬다. */
    private Address getAddress(long memberId, long addressId) {
        return addresses.findByIdAndMemberId(addressId, memberId)
                .orElseThrow(() -> new BusinessException(MemberErrorCode.ADDRESS_NOT_FOUND));
    }

    private static BusinessException loginRequired() {
        return new BusinessException(MemberErrorCode.LOGIN_REQUIRED);
    }

    public record MemberAddress(long id, AddressDetails details, boolean isDefault) {

        private static MemberAddress of(Member member, Address address) {
            return new MemberAddress(address.getId(), address.getDetails(), member.isDefaultAddress(address.getId()));
        }
    }
}
