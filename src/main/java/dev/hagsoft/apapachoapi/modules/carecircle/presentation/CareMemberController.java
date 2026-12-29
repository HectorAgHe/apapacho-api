package dev.hagsoft.apapachoapi.modules.carecircle.presentation;

import dev.hagsoft.apapachoapi.modules.carecircle.business.CareMemberService;
import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.AddMemberRequest;
import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.EmergencyContactsRequest;
import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.MemberResponse;
import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.UpdateMemberRoleRequest;
import dev.hagsoft.apapachoapi.shared.security.CurrentAccountProvider;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/care-recipients/{recipientId}")
@RequiredArgsConstructor
public class CareMemberController {

    private final CareMemberService service;
    private final CurrentAccountProvider currentAccount;

    @GetMapping("/members")
    public ResponseEntity<List<MemberResponse>> findAll(@PathVariable UUID recipientId) {
        return ResponseEntity.ok(service.findAll(recipientId, currentAccount.currentAccountId()));
    }

    @PostMapping("/members")
    public ResponseEntity<MemberResponse> add(@PathVariable UUID recipientId,
                                              @Valid @RequestBody AddMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.add(recipientId, currentAccount.currentAccountId(), request));
    }

    @PutMapping("/members/{memberId}/role")
    public ResponseEntity<MemberResponse> updateRole(@PathVariable UUID recipientId,
                                                     @PathVariable UUID memberId,
                                                     @Valid @RequestBody UpdateMemberRoleRequest request) {
        return ResponseEntity.ok(
                service.updateRole(recipientId, memberId, currentAccount.currentAccountId(), request));
    }

    @DeleteMapping("/members/{memberId}")
    public ResponseEntity<Void> remove(@PathVariable UUID recipientId, @PathVariable UUID memberId) {
        service.remove(recipientId, memberId, currentAccount.currentAccountId());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/emergency-contacts")
    public ResponseEntity<List<MemberResponse>> replaceEmergencyContacts(
            @PathVariable UUID recipientId, @Valid @RequestBody EmergencyContactsRequest request) {
        return ResponseEntity.ok(
                service.replaceEmergencyContacts(recipientId, currentAccount.currentAccountId(), request));
    }
}
