package si.result.eearly.test;

import java.util.UUID;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * A caretaker and its facility, which every stored schedule needs. The core libraries have no entity
 * for them (they belong to the backoffice module), so {@link #insert} writes the rows directly.
 */
public record TestCaretaker(UUID id, UUID facilityId) {

  /** New ids without database rows, for schedules that are never saved. */
  public static TestCaretaker unsaved() {
    return new TestCaretaker(UUID.randomUUID(), UUID.randomUUID());
  }

  /** Inserts a new facility and caretaker into the core schema. */
  public static TestCaretaker insert(DataSource dataSource) {
    TestCaretaker caretaker = unsaved();
    JdbcTemplate jdbc = new JdbcTemplate(dataSource);
    jdbc.update("insert into " + CorePostgres.SCHEMA + ".facility (id, name, description)"
        + " values (?, 'Test facility', 'Test description')", caretaker.facilityId());
    jdbc.update("insert into " + CorePostgres.SCHEMA + ".caretaker (id, name, facility_id)"
        + " values (?, 'Test caretaker', ?)", caretaker.id(), caretaker.facilityId());
    return caretaker;
  }
}
