package com.piyush.settlegraph.repository;

import com.piyush.settlegraph.model.Settlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {

    List<Settlement> findByGroupIdOrderById(Long groupId);

    long countByGroupId(Long groupId);

    @Query("""
            select new com.piyush.settlegraph.repository.MemberTotal(s.fromMember.id, sum(s.amountPaise))
            from Settlement s where s.group.id = :groupId group by s.fromMember.id
            """)
    List<MemberTotal> totalSentPerMember(@Param("groupId") Long groupId);

    @Query("""
            select new com.piyush.settlegraph.repository.MemberTotal(s.toMember.id, sum(s.amountPaise))
            from Settlement s where s.group.id = :groupId group by s.toMember.id
            """)
    List<MemberTotal> totalReceivedPerMember(@Param("groupId") Long groupId);
}
