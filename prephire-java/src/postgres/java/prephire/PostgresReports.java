package prephire;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
final class PostgresReports implements Prephire.ReportDatabase {
    private final JdbcTemplate jdbc;

    PostgresReports(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Prephire.HistoryEntry> history(String owner) {
        return jdbc.query("""
                SELECT attempt_id, completed, title, score
                FROM prephire_reports WHERE report_owner = ?
                """, (row, index) -> new Prephire.HistoryEntry(
                row.getObject("attempt_id", UUID.class), row.getTimestamp("completed").toInstant(),
                row.getString("title"), row.getObject("score", Integer.class)), owner);
    }

    @Override
    public Optional<byte[]> find(String owner, UUID attempt) {
        return jdbc.query("SELECT pdf FROM prephire_reports WHERE report_owner = ? AND attempt_id = ?",
                (row, index) -> row.getBytes("pdf"), owner, attempt).stream().findFirst();
    }

    @Override
    public void save(String owner, Prephire.HistoryEntry entry, byte[] pdf) {
        jdbc.update("""
                INSERT INTO prephire_reports (report_owner, attempt_id, completed, title, score, pdf)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (report_owner, attempt_id) DO NOTHING
                """, owner, entry.id(), Timestamp.from(entry.completed()), entry.title(), entry.score(), pdf);
    }
}
