package dev.hagsoft.apapachoapi.shared.security;

import java.util.UUID;

/**
 * Responde "¿quién está haciendo esta petición?".
 *
 * <p>Los controllers dependen de esta interfaz y no saben cómo se identificó la persona. Hoy hay un
 * usuario simulado; cuando exista el login real (JWT) se agrega otra implementación y los módulos
 * no cambian.</p>
 */
public interface CurrentAccountProvider {

    /**
     * @return id de la cuenta autenticada
     * @throws dev.hagsoft.apapachoapi.shared.error.ApiException con UNAUTHORIZED si no hay ninguna
     */
    UUID currentAccountId();
}
