package com.piyush.settlegraph.model;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * A group of people sharing expenses (a hostel room, a trip...).
 * "groups" is a reserved word in MySQL 8, so the table name is quoted with backticks.
 */
@Entity
@Table(name = "`groups`")
public class Group {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Group() {
    }

    public Group(String name) {
        this.name = name;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public Instant getCreatedAt() { return createdAt; }
}
