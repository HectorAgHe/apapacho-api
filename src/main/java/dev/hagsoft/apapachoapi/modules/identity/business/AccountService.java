package dev.hagsoft.apapachoapi.modules.identity.business;

import dev.hagsoft.apapachoapi.modules.identity.business.dto.AccountSummary;
import dev.hagsoft.apapachoapi.modules.identity.data.Account;
import dev.hagsoft.apapachoapi.modules.identity.data.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** Puerta de entrada al módulo identity: los demás módulos consultan cuentas solo por aquí. */
@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;

    @Transactional(readOnly = true)
    public boolean exists(UUID accountId) {
        return accountRepository.existsById(accountId);
    }

    @Transactional(readOnly = true)
    public Optional<AccountSummary> findByEmail(String email) {
        return accountRepository.findByEmailIgnoreCase(email.strip()).map(AccountService::toSummary);
    }

    /** Trae varias cuentas en una sola consulta (evita una consulta por persona, el problema N+1). */
    @Transactional(readOnly = true)
    public Map<UUID, AccountSummary> findSummaries(Collection<UUID> accountIds) {
        return accountRepository.findAllById(accountIds).stream()
                .map(AccountService::toSummary)
                .collect(Collectors.toMap(AccountSummary::id, summary -> summary));
    }

    private static AccountSummary toSummary(Account account) {
        return new AccountSummary(account.getId(), account.getName());
    }
}
