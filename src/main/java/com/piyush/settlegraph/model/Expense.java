package com.piyush.settlegraph.model;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * One expense, e.g. "Rahul paid 900 for dinner".
 * Money is stored as whole paise (long) so there are no floating-point rounding errors.
 */
@Entity
@Table(name = "expenses")
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paid_by_member_id", nullable = false)
    private Member paidBy;

    @Column(name = "amount_paise", nullable = false)
    private long amountPaise;

    @Column(nullable = false, length = 200)
    private String description;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Expense() {
    }

    public Expense(Group group, Member paidBy, long amountPaise, String description) {
        this.group = group;
        this.paidBy = paidBy;
        this.amountPaise = amountPaise;
        this.description = description;
    }

    public Long getId() { return id; }
    public Group getGroup() { return group; }
    public Member getPaidBy() { return paidBy; }
    public long getAmountPaise() { return amountPaise; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
}
