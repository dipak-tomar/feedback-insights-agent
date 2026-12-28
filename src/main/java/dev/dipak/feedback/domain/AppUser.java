package dev.dipak.feedback.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "app_user")
public class AppUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(name = "business_id", nullable = false)
    private Long businessId;

    protected AppUser() {}

    public AppUser(String username, String passwordHash, Role role, Long businessId) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.businessId = businessId;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public Long getBusinessId() { return businessId; }
}
