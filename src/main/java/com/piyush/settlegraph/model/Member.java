package com.piyush.settlegraph.model;

import jakarta.persistence.*;

@Entity
@Table(name = "members",
        uniqueConstraints = @UniqueConstraint(columnNames = {"group_id", "name"}))
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    protected Member() {
    }

    public Member(String name, Group group) {
        this.name = name;
        this.group = group;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public Group getGroup() { return group; }
}
