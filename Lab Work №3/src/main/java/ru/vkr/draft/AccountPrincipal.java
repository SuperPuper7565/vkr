package ru.vkr.draft;

import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

public final class AccountPrincipal extends User {
    private final Long specialistId;

    public AccountPrincipal(String username, String passwordHash, String role, Long specialistId) {
        super(username, passwordHash, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        this.specialistId = specialistId;
    }

    public Long specialistId() {
        return specialistId;
    }
}
