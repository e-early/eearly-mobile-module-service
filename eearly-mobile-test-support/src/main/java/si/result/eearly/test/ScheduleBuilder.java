package si.result.eearly.test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import si.result.eearly.domain.enums.MeasurementMode;
import si.result.eearly.domain.enums.ScheduledMode;
import si.result.eearly.domain.profile.Profile;
import si.result.eearly.domain.schedule.Schedule;
import si.result.eearly.domain.schedule.ScheduleEntry;

/**
 * Builds an active schedule with one daily single measurement per type (heart rate by default) for a
 * caretaker. Before the schedule is saved, the caretaker must exist ({@link TestCaretaker#insert})
 * and the profiles passed to {@link #patients} must be saved.
 */
public final class ScheduleBuilder {

  private UUID id = UUID.randomUUID();
  private String name = "Test schedule";
  private boolean active = true;
  private List<CoreMeasurementType> types = List.of(CoreMeasurementType.HEART_RATE);
  private final List<Profile> profiles = new ArrayList<>();
  private OffsetDateTime scheduledAt = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MINUTES);

  private final TestCaretaker caretaker;

  private ScheduleBuilder(TestCaretaker caretaker) {
    this.caretaker = caretaker;
  }

  public static ScheduleBuilder schedule(TestCaretaker caretaker) {
    return new ScheduleBuilder(caretaker);
  }

  public ScheduleBuilder id(UUID id) {
    this.id = id;
    return this;
  }

  public ScheduleBuilder name(String name) {
    this.name = name;
    return this;
  }

  public ScheduleBuilder active(boolean active) {
    this.active = active;
    return this;
  }

  public ScheduleBuilder measurements(CoreMeasurementType... types) {
    this.types = List.of(types);
    return this;
  }

  public ScheduleBuilder patients(Profile... patients) {
    profiles.addAll(Arrays.asList(patients));
    return this;
  }

  public ScheduleBuilder scheduledAt(OffsetDateTime scheduledAt) {
    this.scheduledAt = scheduledAt;
    return this;
  }

  /** The entity with mutable lists, ready to be saved with ScheduleRepository. */
  public Schedule build() {
    Schedule schedule = Schedule.createSchedule(caretaker.id(), id.toString(), name,
        "Test description", active, caretaker.facilityId());
    List<ScheduleEntry> entries = new ArrayList<>();
    for (CoreMeasurementType type : types) {
      entries.add(ScheduleEntry.createScheduleEntry(null, type.reference(), "Test entry",
          MeasurementMode.SINGLE, 0, scheduledAt, 1, ScheduledMode.ONCE_A_DAY));
    }
    schedule.setScheduleEntries(entries);
    schedule.setProfiles(new ArrayList<>(profiles));
    return schedule;
  }
}
