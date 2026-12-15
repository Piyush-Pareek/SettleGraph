package com.piyush.settlegraph.model;

import jakarta.persistence.*;
import java.time.Instant;

/** A recorded payment "from pays to amount", created by the settle-up step. */
@Entity
@Table(name = "settlements")
public class Settlement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_member_id", nullable = false)
    private Member fromMember;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_member_id", nullable = false)
    private Member toMember;

    @Column(name = "amount_paise", nullable = false)
    private long amountPaise;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Settlement() {
    }

    public Settlement(Group group, Member fromMember, Member toMember, long amountPaise) {
        this.group = group;
        this.fromMember = fromMember;
        this.toMember = toMember;
        this.amountPaise = amountPaise;
    }

    public Long getId() { return id; }
    public Group getGroup() { return group; }
    public Member getFromMember() { return fromMember; }
    public Member getToMember() { return toMember; }
    public long getAmountPaise() { return amountPaise; }
    public Instant getCreatedAt() { return createdAt; }
}
