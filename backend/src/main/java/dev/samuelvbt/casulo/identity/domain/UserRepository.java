package dev.samuelvbt.casulo.identity.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    Optional<User> findByPublicCode(String publicCode);

    boolean existsByPublicCode(String publicCode);
}
