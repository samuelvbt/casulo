package dev.samuelvbt.casulo.finance.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentMethodRepository extends JpaRepository<PaymentMethod, UUID> {

    List<PaymentMethod> findByWorkspaceIdAndArchivedAtIsNullOrderByNameAsc(UUID workspaceId);

    Optional<PaymentMethod> findByIdAndWorkspaceIdAndArchivedAtIsNull(UUID id, UUID workspaceId);

    /** Ativas com o mesmo nome no mesmo grupo de unicidade: compartilhadas (sem dono) ou do mesmo dono. */
    default List<PaymentMethod> findActiveByName(UUID workspaceId, PaymentMethodScope scope, UUID ownerUserId,
                                                 String name) {
        return scope == PaymentMethodScope.SHARED
                ? findByWorkspaceIdAndOwnerUserIdIsNullAndNameIgnoreCaseAndArchivedAtIsNull(workspaceId, name)
                : findByWorkspaceIdAndOwnerUserIdAndNameIgnoreCaseAndArchivedAtIsNull(workspaceId, ownerUserId, name);
    }

    List<PaymentMethod> findByWorkspaceIdAndOwnerUserIdIsNullAndNameIgnoreCaseAndArchivedAtIsNull(
            UUID workspaceId, String name);

    List<PaymentMethod> findByWorkspaceIdAndOwnerUserIdAndNameIgnoreCaseAndArchivedAtIsNull(
            UUID workspaceId, UUID ownerUserId, String name);

    List<PaymentMethod> findByWorkspaceIdAndScopeAndOwnerUserIdAndArchivedAtIsNull(
            UUID workspaceId, PaymentMethodScope scope, UUID ownerUserId);
}
