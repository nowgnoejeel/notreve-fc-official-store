package com.notrevefc.store.member.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AddressRepository extends JpaRepository<Address, Long> {

    List<Address> findByMemberIdOrderById(long memberId);

    Optional<Address> findByIdAndMemberId(long id, long memberId);

    Optional<Address> findFirstByMemberIdAndIdNotOrderByIdDesc(long memberId, long excludedId);

    int countByMemberId(long memberId);
}
