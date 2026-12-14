package dev.samuelvbt.casulo.finance.application;

import dev.samuelvbt.casulo.finance.domain.PaymentMethod;
import dev.samuelvbt.casulo.finance.domain.PaymentMethodRepository;
import dev.samuelvbt.casulo.finance.domain.PaymentMethodScope;
import dev.samuelvbt.casulo.finance.domain.PaymentMethodType;
import dev.samuelvbt.casulo.shared.error.DomainException;
import dev.samuelvbt.casulo.workspace.api.WorkspaceAccess;
import dev.samuelvbt.casulo.workspace.domain.WorkspacePermission;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Formas de pagamento. Compartilhadas: escrita exige {@code MANAGE_FAMILY_RECORDS}.
 * Individuais: criar exige {@code CREATE_ENTRIES}; editar e arquivar, só o dono.
 */
@Service
@Transactional
public class PaymentMethodService {

    private final PaymentMethodRepository paymentMethods;
    private final WorkspaceAccess access;
    private final Clock clock;

    public PaymentMethodService(PaymentMethodRepository paymentMethods, WorkspaceAccess access, Clock clock) {
        this.paymentMethods = paymentMethods;
        this.access = access;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<PaymentMethodView> list(UUID workspaceId, UUID userId) {
        access.requireMember(workspaceId, userId);
        return paymentMethods.findByWorkspaceIdAndArchivedAtIsNullOrderByNameAsc(workspaceId).stream()
                .map(PaymentMethodView::of)
                .toList();
    }

    public PaymentMethodView create(UUID workspaceId, UUID userId, String name, PaymentMethodType type,
                                    PaymentMethodScope scope) {
        PaymentMethod method;
        if (scope == PaymentMethodScope.SHARED) {
            access.requirePermission(workspaceId, userId, WorkspacePermission.MANAGE_FAMILY_RECORDS);
            method = PaymentMethod.shared(workspaceId, name, type);
        } else {
            access.requirePermission(workspaceId, userId, WorkspacePermission.CREATE_ENTRIES);
            method = PaymentMethod.individual(workspaceId, name, type, userId);
        }
        ensureNameFree(method.getWorkspaceId(), method.getScope(), method.getOwnerUserId(), name, null);
        return PaymentMethodView.of(paymentMethods.save(method));
    }

    public PaymentMethodView update(UUID workspaceId, UUID userId, UUID paymentMethodId, String name) {
        PaymentMethod method = findWritable(workspaceId, userId, paymentMethodId);
        ensureNameFree(workspaceId, method.getScope(), method.getOwnerUserId(), name, paymentMethodId);
        method.rename(name);
        paymentMethods.flush();
        return PaymentMethodView.of(method);
    }

    public void archive(UUID workspaceId, UUID userId, UUID paymentMethodId) {
        findWritable(workspaceId, userId, paymentMethodId).archive(clock.instant());
    }

    /** Chamado na transação em que a pessoa deixa o espaço; se falhar, a saída é desfeita. */
    void archiveIndividualOf(UUID workspaceId, UUID userId) {
        paymentMethods.findByWorkspaceIdAndScopeAndOwnerUserIdAndArchivedAtIsNull(
                        workspaceId, PaymentMethodScope.INDIVIDUAL, userId)
                .forEach(method -> method.archive(clock.instant()));
        paymentMethods.flush();
    }

    private PaymentMethod findWritable(UUID workspaceId, UUID userId, UUID paymentMethodId) {
        access.requireMember(workspaceId, userId);
        PaymentMethod method = paymentMethods.findByIdAndWorkspaceIdAndArchivedAtIsNull(paymentMethodId, workspaceId)
                .orElseThrow(() -> DomainException.notFound("PAYMENT_METHOD_NOT_FOUND",
                        "Forma de pagamento não encontrada."));
        if (method.getScope() == PaymentMethodScope.SHARED) {
            access.requirePermission(workspaceId, userId, WorkspacePermission.MANAGE_FAMILY_RECORDS);
        } else if (!method.isOwnedBy(userId)) {
            throw DomainException.forbidden("NOT_PAYMENT_METHOD_OWNER",
                    "Só quem é dono desta forma de pagamento pode alterá-la.");
        }
        return method;
    }

    private void ensureNameFree(UUID workspaceId, PaymentMethodScope scope, UUID ownerUserId, String name,
                                UUID ignoredId) {
        boolean taken = paymentMethods.findActiveByName(workspaceId, scope, ownerUserId, name.strip()).stream()
                .anyMatch(other -> !other.getId().equals(ignoredId));
        if (taken) {
            throw DomainException.conflict("PAYMENT_METHOD_NAME_TAKEN",
                    "Já existe uma forma de pagamento ativa com esse nome.");
        }
    }
}
