package com.piyush.settlegraph.repository;

import com.piyush.settlegraph.model.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MemberRepository extends JpaRepository<Member, Long> {

    List<Member> findByGroupIdOrderById(Long groupId);

    boolean existsByGroupIdAndNameIgnoreCase(Long groupId, String name);
}
