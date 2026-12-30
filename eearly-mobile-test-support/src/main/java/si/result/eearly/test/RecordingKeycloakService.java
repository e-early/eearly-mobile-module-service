package si.result.eearly.test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import si.result.eearly.domain.profile.UpdateUsernameCommand;
import si.result.eearly.domain.user.CreateUserCommand;
import si.result.eearly.domain.user.User;
import si.result.eearly.domain.user.UserToken;
import si.result.eearly.service.KeycloakService;

/**
 * A {@link KeycloakService} without a Keycloak: every user exists unless marked with
 * {@link #markMissing}, and calls are recorded. It does none of the real service's validation.
 * Thread-safe.
 */
public class RecordingKeycloakService implements KeycloakService {

  private final List<UpdateUsernameCommand> usernameUpdates = new CopyOnWriteArrayList<>();
  private final List<User> createdUsers = new CopyOnWriteArrayList<>();
  private final List<UUID> tokenRequests = new CopyOnWriteArrayList<>();
  private final Set<UUID> missingUsers = ConcurrentHashMap.newKeySet();

  @Override
  public void updateUsername(UpdateUsernameCommand command) {
    usernameUpdates.add(command);
  }

  @Override
  public User createUser(CreateUserCommand command) {
    String id = UUID.randomUUID().toString();
    User user = new User(id, command.firstName(), command.lastName(), command.email(),
        "test-user-" + id);
    createdUsers.add(user);
    return user;
  }

  @Override
  public boolean userExists(UUID userId) {
    return !missingUsers.contains(userId);
  }

  @Override
  public UserToken getUserToken(UUID userId) {
    tokenRequests.add(userId);
    return new UserToken("test-access-token", "test-refresh-token");
  }

  public void markMissing(UUID userId) {
    missingUsers.add(userId);
  }

  public List<UpdateUsernameCommand> usernameUpdates() {
    return List.copyOf(usernameUpdates);
  }

  public List<User> createdUsers() {
    return List.copyOf(createdUsers);
  }

  public List<UUID> tokenRequests() {
    return List.copyOf(tokenRequests);
  }

  public void reset() {
    usernameUpdates.clear();
    createdUsers.clear();
    tokenRequests.clear();
    missingUsers.clear();
  }
}
