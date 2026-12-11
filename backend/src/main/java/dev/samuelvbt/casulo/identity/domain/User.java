package dev.samuelvbt.casulo.identity.domain;

import dev.samuelvbt.casulo.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(schema = "identity", name = "users")
public class User extends BaseEntity {

    @Column(nullable = false, length = 120)
    private String name;

    /** Sempre em minúsculas, para que "Ana@x.com" e "ana@x.com" sejam a mesma conta. */
    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    /** Código curto para ser encontrado por outras pessoas, como "SV8K4P". */
    @Column(name = "public_code", nullable = false, length = 6)
    private String publicCode;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {
    }

    public User(String name, String email, String passwordHash, String publicCode) {
        this.name = name.strip();
        this.email = normalizeEmail(email);
        this.passwordHash = passwordHash;
        this.publicCode = publicCode;
    }

    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase();
    }

    public void markEmailVerified(Instant verifiedAt) {
        if (emailVerifiedAt == null) {
            emailVerifiedAt = verifiedAt;
        }
    }

    public boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }

    @PrePersist
    @PreUpdate
    void touchUpdatedAt() {
        updatedAt = Instant.now();
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getPublicCode() {
        return publicCode;
    }
}
