package dev.samuelvbt.casulo.identity.api;

import dev.samuelvbt.casulo.identity.domain.User;
import dev.samuelvbt.casulo.identity.domain.UserRepository;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * API pública do módulo identity. Outros módulos consultam pessoas por aqui,
 * nunca pelo {@link UserRepository}.
 */
@Service
@Transactional(readOnly = true)
public class UserDirectory {

    private final UserRepository users;

    public UserDirectory(UserRepository users) {
        this.users = users;
    }

    public Optional<UserSummary> findById(UUID userId) {
        return users.findById(userId).map(UserDirectory::toSummary);
    }

    public Optional<UserSummary> findByPublicCode(String publicCode) {
        return users.findByPublicCode(publicCode.strip().toUpperCase()).map(UserDirectory::toSummary);
    }

    public Map<UUID, UserSummary> findAllById(Collection<UUID> userIds) {
        return users.findAllById(userIds).stream()
                .map(UserDirectory::toSummary)
                .collect(Collectors.toMap(UserSummary::id, Function.identity()));
    }

    public Optional<UserContact> findContact(UUID userId) {
        return users.findById(userId).map(user -> new UserContact(user.getName(), user.getEmail()));
    }

    private static UserSummary toSummary(User user) {
        return new UserSummary(user.getId(), user.getName(), user.getPublicCode());
    }
}
