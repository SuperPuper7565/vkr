package ru.vkr.draft;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DemoAccounts implements ApplicationRunner {
    private final JdbcAccountRepository accounts;
    private final PasswordEncoder encoder;
    private final String password;

    public DemoAccounts(JdbcAccountRepository accounts, PasswordEncoder encoder,
                        @Value("${demo.password}") String password) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        accounts.addDemoSpecialist("yuri", encoder.encode(password), 1);
        accounts.addDemoSpecialist("alexey", encoder.encode(password), 2);
    }
}
