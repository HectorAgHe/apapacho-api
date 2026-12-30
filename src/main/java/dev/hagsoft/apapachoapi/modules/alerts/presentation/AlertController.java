package dev.hagsoft.apapachoapi.modules.alerts.presentation;

import dev.hagsoft.apapachoapi.modules.alerts.business.AlertService;
import dev.hagsoft.apapachoapi.modules.alerts.business.dto.AlertResponse;
import dev.hagsoft.apapachoapi.shared.security.CurrentAccountProvider;
import dev.hagsoft.apapachoapi.shared.web.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Lo que usa la familia (Care). "Yo atiendo" y cerrar son PUT y no POST porque repetirlos deja todo igual:
 * PUT significa "que quede así".
 */
@RestController
@RequestMapping("/api/v1/care-recipients/{recipientId}/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;
    private final CurrentAccountProvider currentAccount;

    @GetMapping
    public PageResponse<AlertResponse> findAll(@PathVariable UUID recipientId, Pageable pageable) {
        return alertService.findAll(recipientId, currentAccount.currentAccountId(), pageable);
    }

    @GetMapping("/{alertId}")
    public AlertResponse findOne(@PathVariable UUID recipientId, @PathVariable UUID alertId) {
        return alertService.findOne(recipientId, alertId, currentAccount.currentAccountId());
    }

    @PutMapping("/{alertId}/acknowledgement")
    public AlertResponse acknowledge(@PathVariable UUID recipientId, @PathVariable UUID alertId) {
        return alertService.acknowledge(recipientId, alertId, currentAccount.currentAccountId());
    }

    @PutMapping("/{alertId}/resolution")
    public AlertResponse resolve(@PathVariable UUID recipientId, @PathVariable UUID alertId) {
        return alertService.resolve(recipientId, alertId, currentAccount.currentAccountId());
    }
}
