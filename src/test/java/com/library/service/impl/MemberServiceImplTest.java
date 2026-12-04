package com.library.service.impl;

import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Member;
import com.library.domain.model.MembershipType;
import com.library.repository.MemberRepository;
import com.library.repository.TransactionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberServiceImplTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private TransactionManager transactionManager;

    private MemberServiceImpl service;

    @BeforeEach
    void setUp() {
        lenient().when(transactionManager.inTransaction(any())).thenAnswer(inv -> {
            Supplier<?> work = inv.getArgument(0);
            return work.get();
        });
        service = new MemberServiceImpl(memberRepository, transactionManager);
    }

    @Test
    void registerMember_savesUniqueMember() {
        when(memberRepository.existsByMemberNo("M-1")).thenReturn(false);
        when(memberRepository.existsByEmail("ali@test.com")).thenReturn(false);
        when(memberRepository.save(any(Member.class))).thenAnswer(inv -> inv.getArgument(0));

        Member saved = service.registerMember("M-1", "Ali Veli", "ali@test.com", "05551112233", MembershipType.STUDENT);

        assertThat(saved.getMemberNo()).isEqualTo("M-1");
        assertThat(saved.getEmail()).isEqualTo("ali@test.com");
        assertThat(saved.getMembershipType()).isEqualTo(MembershipType.STUDENT);
        verify(memberRepository).save(any(Member.class));
    }

    @Test
    void registerMember_duplicateMemberNo_throwsBusinessRuleException() {
        when(memberRepository.existsByMemberNo("M-1")).thenReturn(true);

        assertThatThrownBy(() -> service.registerMember("M-1", "Ali Veli", null, null, MembershipType.STANDARD))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void getById_missingMember_throwsNotFoundException() {
        when(memberRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(NotFoundException.class);
    }
}