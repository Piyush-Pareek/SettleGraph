package com.piyush.settlegraph.model;

import jakarta.persistence.*;

/** How much of one expense a single member owes. */
@Entity
@Table(name = "expense_splits")
public class ExpenseSplit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "expense_id", nullable = false)
    private Expense expense;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(name = "share_paise", nullable = false)
    private long sharePaise;

    protected ExpenseSplit() {
    }

    public ExpenseSplit(Expense expense, Member member, long sharePaise) {
        this.expense = expense;
        this.member = member;
        this.sharePaise = sharePaise;
    }

    public Long getId() { return id; }
    public Expense getExpense() { return expense; }
    public Member getMember() { return member; }
    public long getSharePaise() { return sharePaise; }
}
