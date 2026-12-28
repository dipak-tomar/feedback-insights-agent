package dev.dipak.feedback.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "business")
public class Business {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    protected Business() {}

    public Business(String name) { this.name = name; }

    public Long getId() { return id; }
    public String getName() { return name; }
}
