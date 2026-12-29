package dev.hagsoft.apapachoapi.modules.identity.business;

import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.security.CurrentAccountProvider;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

/** Comprueba que el usuario simulado no exista fuera del perfil dev. */
class NoLoginCurrentAccountProviderTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withBean(HttpServletRequest.class, () -> mock(HttpServletRequest.class))
            .withBean(AccountService.class, () -> mock(AccountService.class))
            .withUserConfiguration(DevCurrentAccountProvider.class, NoLoginCurrentAccountProvider.class);

    @Test
    void perfilProd_conCualquierPeticion_nadieEstaAutenticado() {
        runner.withPropertyValues("spring.profiles.active=prod").run(context -> {
            assertThat(context).doesNotHaveBean(DevCurrentAccountProvider.class);
            CurrentAccountProvider provider = context.getBean(CurrentAccountProvider.class);
            assertThatThrownBy(provider::currentAccountId).isInstanceOf(ApiException.class);
        });
    }
}
