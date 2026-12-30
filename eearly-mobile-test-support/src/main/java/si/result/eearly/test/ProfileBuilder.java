package si.result.eearly.test;

import java.util.UUID;
import si.result.eearly.domain.profile.Profile;
import si.result.eearly.domain.profile.ProfileLanguage;
import si.result.eearly.domain.profile.UpsertProfileCommand;

/**
 * Builds a patient profile without personal data: no picture, date of birth or sex, default
 * language and notifications as for a new profile.
 */
public final class ProfileBuilder {

  private final UUID userId;
  private String language = ProfileLanguage.DEFAULT;
  private boolean measurementDueNotification;
  private Integer measurementDueMinutes;

  private ProfileBuilder(UUID userId) {
    this.userId = userId;
  }

  public static ProfileBuilder profile() {
    return new ProfileBuilder(UUID.randomUUID());
  }

  public static ProfileBuilder profile(UUID userId) {
    return new ProfileBuilder(userId);
  }

  public ProfileBuilder language(String language) {
    this.language = language;
    return this;
  }

  public ProfileBuilder measurementDueNotification(int minutes) {
    this.measurementDueNotification = true;
    this.measurementDueMinutes = minutes;
    return this;
  }

  /** The entity, ready to be saved with ProfileRepository. */
  public Profile build() {
    Profile profile = Profile.createProfileFromUpsertCommand(new byte[0], command());
    profile.setLanguage(language);
    return profile;
  }

  /** The command for ProfileService.upsertProfile, which has no language. */
  public UpsertProfileCommand command() {
    return new UpsertProfileCommand(userId.toString(), new byte[0], false, null,
        measurementDueNotification, measurementDueMinutes, true, true);
  }
}
