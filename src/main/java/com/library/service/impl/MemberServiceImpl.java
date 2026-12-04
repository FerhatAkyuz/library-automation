package com.library.service.impl;

import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Member;
import com.library.domain.enums.MembershipType;
import com.library.repository.MemberRepository;
import com.library.repository.TransactionManager;
import com.library.security.Authorizer;
import com.library.service.MemberService;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class MemberServiceImpl implements MemberService {

    private static final String ENTITY_LABEL = "Üye";

    private final MemberRepository memberRepository;
    private final TransactionManager transactionManager;
    private final Authorizer authorizer;

    public MemberServiceImpl(MemberRepository memberRepository,
                             TransactionManager transactionManager,
                             Authorizer authorizer) {
        this.memberRepository = Objects.requireNonNull(memberRepository, "memberRepository");
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager");
        this.authorizer = Objects.requireNonNull(authorizer, "authorizer");
    }

    @Override
    public Member registerMember(String memberNo, String fullName, String email, String phone,
                                 MembershipType membershipType) {
        authorizer.requireStaff();
        Member member = new Member();
        member.setMemberNo(memberNo);
        member.setFullName(fullName);
        member.setEmail(email);
        member.setPhone(phone);
        member.setMembershipType(membershipType == null ? MembershipType.STANDARD : membershipType);

        return transactionManager.inTransaction(() -> {
            if (memberRepository.existsByMemberNo(member.getMemberNo())) {
                throw new BusinessRuleException("Bu üye numarası zaten kayıtlı: " + member.getMemberNo());
            }
            if (member.getEmail() != null && memberRepository.existsByEmail(member.getEmail())) {
                throw new BusinessRuleException("Bu e-posta adresi zaten kayıtlı: " + member.getEmail());
            }
            return memberRepository.save(member);
        });
    }

    @Override
    public Member updateMember(Member member) {
        authorizer.requireStaff();
        Objects.requireNonNull(member, "member");
        if (member.isNew()) {
            throw new BusinessRuleException("Güncellenecek üyenin geçerli bir kimliği olmalıdır.");
        }
        return transactionManager.inTransaction(() -> {
            memberRepository.findById(member.getId())
                    .orElseThrow(() -> new NotFoundException(ENTITY_LABEL, member.getId()));
            memberRepository.findByMemberNo(member.getMemberNo())
                    .filter(existing -> !existing.getId().equals(member.getId()))
                    .ifPresent(existing -> {
                        throw new BusinessRuleException("Bu üye numarası başka bir üyeye ait: " + member.getMemberNo());
                    });
            if (member.getEmail() != null) {
                memberRepository.findByEmail(member.getEmail())
                        .filter(existing -> !existing.getId().equals(member.getId()))
                        .ifPresent(existing -> {
                            throw new BusinessRuleException("Bu e-posta adresi başka bir üyeye ait: " + member.getEmail());
                        });
            }
            return memberRepository.save(member);
        });
    }

    @Override
    public Member getById(Long id) {
        authorizer.requireStaff();
        Objects.requireNonNull(id, "id");
        return memberRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ENTITY_LABEL, id));
    }

    @Override
    public Optional<Member> findByMemberNo(String memberNo) {
        authorizer.requireStaff();
        Objects.requireNonNull(memberNo, "memberNo");
        return memberRepository.findByMemberNo(memberNo);
    }

    @Override
    public List<Member> searchByName(String fragment) {
        authorizer.requireStaff();
        Objects.requireNonNull(fragment, "fragment");
        return memberRepository.searchByName(fragment);
    }

    @Override
    public List<Member> listAll() {
        authorizer.requireStaff();
        return memberRepository.findAll();
    }

    @Override
    public Member setActive(Long memberId, boolean active) {
        authorizer.requireStaff();
        Objects.requireNonNull(memberId, "memberId");
        return transactionManager.inTransaction(() -> {
            Member member = memberRepository.findById(memberId)
                    .orElseThrow(() -> new NotFoundException(ENTITY_LABEL, memberId));
            member.setActive(active);
            return memberRepository.save(member);
        });
    }
}