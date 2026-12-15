package com.piyush.settlegraph.repository;

import com.piyush.settlegraph.model.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findByGroupIdOrderById(Long groupId);

    /** Total paid by each member in a group. */
    @Query("""
            select new com.piyush.settlegraph.repository.MemberTotal(e.paidBy.id, sum(e.amountPaise))
            from Expense e where e.group.id = :groupId group by e.paidBy.id
            """)
    List<MemberTotal> totalPaidPerMember(@Param("groupId") Long groupId);
}
