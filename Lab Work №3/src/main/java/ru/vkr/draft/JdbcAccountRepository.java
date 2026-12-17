package ru.vkr.draft;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcAccountRepository implements UserDetailsService {
    private final JdbcTemplate db;

    public JdbcAccountRepository(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public AccountPrincipal loadUserByUsername(String username) {
        var accounts = db.query("""
                SELECT username, password_hash, role, specialist_id
                FROM user_account WHERE username = ?
                """, (rs, row) -> new AccountPrincipal(rs.getString("username"),
                rs.getString("password_hash"), rs.getString("role"),
                rs.getObject("specialist_id", Long.class)), username);
        if (accounts.isEmpty()) {
            throw new UsernameNotFoundException("Unknown account");
        }
        return accounts.getFirst();
    }

    public void addDemoSpecialist(String username, String hash, long specialistId) {
        db.update("""
                INSERT INTO user_account (username, password_hash, role, specialist_id)
                VALUES (?, ?, 'SPECIALIST', ?) ON CONFLICT (username) DO NOTHING
                """, username, hash, specialistId);
    }
}
