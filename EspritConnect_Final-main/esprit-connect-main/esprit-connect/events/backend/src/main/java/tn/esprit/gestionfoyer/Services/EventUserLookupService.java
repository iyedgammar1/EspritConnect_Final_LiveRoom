package tn.esprit.gestionfoyer.Services;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EventUserLookupService {

    private final JdbcTemplate jdbcTemplate;

    public List<EventUser> findActiveAdmins() {
        return jdbcTemplate.query(
                """
                select id, email,
                       coalesce(nullif(full_name, ''), concat(first_name, ' ', last_name), email) as full_name
                from users
                where role = 'ADMIN'
                  and status = 'ACTIVE'
                """,
                (rs, rowNum) -> new EventUser(
                        rs.getLong("id"),
                        rs.getString("email"),
                        rs.getString("full_name")
                )
        );
    }

    public record EventUser(Long id, String email, String fullName) {
    }
}
