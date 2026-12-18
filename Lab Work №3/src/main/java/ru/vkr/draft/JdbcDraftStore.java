package ru.vkr.draft;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static ru.vkr.draft.Model.*;

@Repository
public class JdbcDraftStore implements DraftReader, DraftWriter {
    private final JdbcTemplate db;

    public JdbcDraftStore(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public Input load(long specialistId, LocalDate week) {
        LocalDateTime from = week.atStartOfDay();
        LocalDateTime until = from.plusWeeks(1);
        var slots = db.query("""
                SELECT id, starts_at, ends_at, preferred FROM slot
                WHERE specialist_id = ? AND starts_at >= ? AND ends_at <= ?
                ORDER BY starts_at
                """, (rs, i) -> new Slot(rs.getLong("id"),
                rs.getObject("starts_at", LocalDateTime.class),
                rs.getObject("ends_at", LocalDateTime.class), rs.getBoolean("preferred")),
                specialistId, from, until);
        var clients = db.queryForList("""
                SELECT client_id FROM regular_client WHERE specialist_id = ? ORDER BY client_id
                """, Long.class, specialistId);
        var busy = db.query("""
                WITH visits AS (
                    SELECT s.specialist_id, v.client_id, s.starts_at, s.ends_at
                    FROM confirmed_visit v JOIN slot s ON s.id = v.slot_id
                    WHERE s.starts_at < ? AND s.ends_at > ?
                ), client_blocks AS (
                    SELECT client_id, starts_at, ends_at FROM visits
                    UNION ALL
                    SELECT client_id, starts_at, ends_at FROM unavailability
                    WHERE starts_at < ? AND ends_at > ?
                )
                SELECT NULL::bigint AS client_id, starts_at, ends_at FROM visits
                WHERE specialist_id = ?
                UNION ALL
                SELECT b.client_id, b.starts_at, b.ends_at FROM client_blocks b
                JOIN regular_client r ON r.client_id = b.client_id
                WHERE r.specialist_id = ?
                """, (rs, i) -> new Busy(rs.getObject("client_id", Long.class),
                rs.getObject("starts_at", LocalDateTime.class),
                rs.getObject("ends_at", LocalDateTime.class)),
                until, from, until, from, specialistId, specialistId);
        var preferences = db.query("""
                SELECT p.client_id, p.slot_id FROM preference p JOIN slot s ON s.id = p.slot_id
                WHERE s.specialist_id = ? AND s.starts_at >= ? AND s.ends_at <= ?
                """, (rs, i) -> new Preference(rs.getLong("client_id"), rs.getLong("slot_id")),
                specialistId, from, until);
        return new Input(slots, clients, busy, preferences);
    }

    @Override
    public long save(long specialistId, LocalDate week, Mode mode, List<Entry> entries) {
        long id = db.queryForObject("""
                INSERT INTO draft (specialist_id, week_start, mode) VALUES (?, ?, ?) RETURNING id
                """, Long.class, specialistId, week, mode.name());
        db.batchUpdate("INSERT INTO draft_entry (draft_id, slot_id, client_id) VALUES (?, ?, ?)",
                entries, 100, (ps, entry) -> {
                    ps.setLong(1, id);
                    ps.setLong(2, entry.slot().id());
                    ps.setObject(3, entry.clientId(), java.sql.Types.BIGINT);
                });
        return id;
    }
}
