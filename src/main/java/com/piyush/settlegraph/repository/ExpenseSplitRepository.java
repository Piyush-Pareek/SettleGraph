package com.piyush.settlegraph.repository;

import com.piyush.settlegraph.model.ExpenseSplit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExpenseSplitRepository extends JpaRepository<ExpenseSplit, Long> {

    /** Total share each member owes across all expenses in a group. */
    @Query("""
            select new com.piyush.settlegraph.repository.MemberTotal(s.member.id, sum(s.sharePaise))
            from ExpenseSplit s where s.expense.group.id = :groupId group by s.member.id
            """)
    List<MemberTotal> totalOwedPerMember(@Param("groupId") Long groupId);
}
