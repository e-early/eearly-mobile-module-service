package si.result.eearly.test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import si.result.eearly.domain.schedule.Schedule;
import si.result.eearly.service.push.PushNotificationService;

/** A {@link PushNotificationService} that sends nothing and records each call. Thread-safe. */
public class RecordingPushNotificationService implements PushNotificationService {

  /** The message id returned for every token notification. */
  public static final String MESSAGE_ID = "test-message-id";

  public record TokenNotification(String token, String title, String body) {
  }

  public record MeasurementReminder(Schedule schedule, String scheduledAt, String scheduleName) {
  }

  private final List<TokenNotification> tokenNotifications = new CopyOnWriteArrayList<>();
  private final List<Schedule> newSchedules = new CopyOnWriteArrayList<>();
  private final List<MeasurementReminder> measurementReminders = new CopyOnWriteArrayList<>();

  @Override
  public String sendNotificationForToken(String token, String title, String body) {
    tokenNotifications.add(new TokenNotification(token, title, body));
    return MESSAGE_ID;
  }

  @Override
  public void sendNewSchedule(Schedule schedule) {
    newSchedules.add(schedule);
  }

  @Override
  public void sendMeasurementReminder(Schedule schedule, String scheduledAt, String scheduleName) {
    measurementReminders.add(new MeasurementReminder(schedule, scheduledAt, scheduleName));
  }

  public List<TokenNotification> tokenNotifications() {
    return List.copyOf(tokenNotifications);
  }

  public List<Schedule> newSchedules() {
    return List.copyOf(newSchedules);
  }

  public List<MeasurementReminder> measurementReminders() {
    return List.copyOf(measurementReminders);
  }

  public void reset() {
    tokenNotifications.clear();
    newSchedules.clear();
    measurementReminders.clear();
  }
}
