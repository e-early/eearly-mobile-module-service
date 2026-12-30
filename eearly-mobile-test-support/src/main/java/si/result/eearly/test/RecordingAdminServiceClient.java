package si.result.eearly.test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.web.client.RestTemplate;
import si.result.eearly.admin.AdminServiceClient;

/** An {@link AdminServiceClient} that reports itself configured and records calls. Thread-safe. */
public class RecordingAdminServiceClient extends AdminServiceClient {

  public record LanguageChange(UUID keycloakId, String language) {
  }

  private final List<LanguageChange> languageChanges = new CopyOnWriteArrayList<>();

  public RecordingAdminServiceClient() {
    super(new RestTemplate(), "", "", "", "", "");
  }

  @Override
  public boolean isConfigured() {
    return true;
  }

  @Override
  public void changePatientLanguage(UUID keycloakId, String language) {
    languageChanges.add(new LanguageChange(keycloakId, language));
  }

  public List<LanguageChange> languageChanges() {
    return List.copyOf(languageChanges);
  }

  public void reset() {
    languageChanges.clear();
  }
}
