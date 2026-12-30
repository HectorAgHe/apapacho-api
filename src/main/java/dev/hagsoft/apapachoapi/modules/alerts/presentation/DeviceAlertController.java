package dev.hagsoft.apapachoapi.modules.alerts.presentation;

import dev.hagsoft.apapachoapi.modules.alerts.business.AlertService;
import dev.hagsoft.apapachoapi.modules.alerts.business.dto.AlertResponse;
import dev.hagsoft.apapachoapi.modules.alerts.business.dto.RaiseAlertRequest;
import dev.hagsoft.apapachoapi.shared.security.CurrentDeviceProvider;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Lo que usa el dispositivo del adulto mayor: hoy la tablet (Home), a futuro también una pulsera o reloj.
 * La ruta no lleva al adulto mayor: se sabe por el dispositivo que llama.
 */
@RestController
@RequestMapping("/api/v1/alerts")
@RequiredArgsConstructor
public class DeviceAlertController {

    private final AlertService alertService;
    private final CurrentDeviceProvider currentDevice;

    @PostMapping
    public ResponseEntity<AlertResponse> raise(@Valid @RequestBody RaiseAlertRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(alertService.raise(currentDevice.currentRecipientId(), request));
    }

    @GetMapping("/{alertId}")
    public AlertResponse findOne(@PathVariable UUID alertId) {
        return alertService.findForDevice(currentDevice.currentRecipientId(), alertId);
    }

    @PutMapping("/{alertId}/cancellation")
    public AlertResponse cancel(@PathVariable UUID alertId) {
        return alertService.cancel(currentDevice.currentRecipientId(), alertId);
    }
}
