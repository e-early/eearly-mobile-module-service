package si.result.eearly.test;

import java.util.function.Supplier;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Runs code as a given caller, for calling gRPC facades and services directly. The previous security
 * context of the thread is restored afterwards. Access rules of the gRPC and HTTP layer are not
 * applied to such direct calls.
 */
public final class CoreSecurity {

  private CoreSecurity() {
  }

  public static void runAs(Authentication authentication, Runnable action) {
    callAs(authentication, () -> {
      action.run();
      return null;
    });
  }

  public static <T> T callAs(Authentication authentication, Supplier<T> action) {
    SecurityContext previous = SecurityContextHolder.getContext();
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(authentication);
    SecurityContextHolder.setContext(context);
    try {
      return action.get();
    } finally {
      SecurityContextHolder.setContext(previous);
    }
  }
}
