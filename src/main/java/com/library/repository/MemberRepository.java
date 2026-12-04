package com.library.repository;

import com.library.domain.model.Member;

import java.util.List;
import java.util.Optional;

public interface MemberRepository extends Repository<Member, Long> {

    Optional<Member> findByMemberNo(String memberNo);

    Optional<Member> findByEmail(String email);

    boolean existsByMemberNo(String memberNo);

    boolean existsByEmail(String email);

    List<Member> searchByName(String fragment);
}