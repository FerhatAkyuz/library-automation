package com.library.service;

import com.library.domain.model.Member;
import com.library.domain.enums.MembershipType;

import java.util.List;
import java.util.Optional;

public interface MemberService {

    Member registerMember(String memberNo, String fullName, String email, String phone, MembershipType membershipType);

    Member updateMember(Member member);

    Member getById(Long id);

    Optional<Member> findByMemberNo(String memberNo);

    List<Member> searchByName(String fragment);

    List<Member> listAll();

    Member setActive(Long memberId, boolean active);
}