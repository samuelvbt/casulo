package dev.samuelvbt.casulo.finance.web;

import dev.samuelvbt.casulo.finance.application.PaymentMethodService;
import dev.samuelvbt.casulo.finance.application.PaymentMethodView;
import dev.samuelvbt.casulo.finance.web.PaymentMethodRequests.CreatePaymentMethodRequest;
import dev.samuelvbt.casulo.finance.web.PaymentMethodRequests.UpdatePaymentMethodRequest;
import dev.samuelvbt.casulo.shared.security.CurrentUser;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspaces/{workspaceId}/payment-methods")
public class PaymentMethodController {

    private final PaymentMethodService paymentMethods;

    public PaymentMethodController(PaymentMethodService paymentMethods) {
        this.paymentMethods = paymentMethods;
    }

    @GetMapping
    public List<PaymentMethodView> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId) {
        return paymentMethods.list(workspaceId, CurrentUser.idOf(jwt));
    }

    @PostMapping
    public ResponseEntity<PaymentMethodView> create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId,
                                                    @Valid @RequestBody CreatePaymentMethodRequest request) {
        PaymentMethodView created = paymentMethods.create(workspaceId, CurrentUser.idOf(jwt), request.name(),
                request.type(), request.scope());
        return ResponseEntity.created(
                        URI.create("/api/v1/workspaces/" + workspaceId + "/payment-methods/" + created.id()))
                .body(created);
    }

    @PutMapping("/{paymentMethodId}")
    public PaymentMethodView update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId,
                                    @PathVariable UUID paymentMethodId,
                                    @Valid @RequestBody UpdatePaymentMethodRequest request) {
        return paymentMethods.update(workspaceId, CurrentUser.idOf(jwt), paymentMethodId, request.name());
    }

    @PostMapping("/{paymentMethodId}/archive")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId,
                        @PathVariable UUID paymentMethodId) {
        paymentMethods.archive(workspaceId, CurrentUser.idOf(jwt), paymentMethodId);
    }
}
