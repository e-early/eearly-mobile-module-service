package si.result.eearly.test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import si.result.eearly.domain.measurement.GetMeasurementsCommand;
import si.result.eearly.domain.measurement.Measurement;
import si.result.eearly.domain.measurement.MeasurementPage;
import si.result.eearly.ehr.EhrbaseClient;

/**
 * An {@link EhrbaseClient} without an EHR server. Records the EHRs and compositions written; reads
 * return the measurements added with {@link #addMeasurement} for the requested EHR, without applying
 * the date or type filters. Written compositions do not show up in reads. Thread-safe.
 *
 * <p>As a bean it still gets the superclass's EHR web client and Keycloak service injected, so it
 * needs a context that contains the core's EHR beans.
 */
public class RecordingEhrbaseClient extends EhrbaseClient {

  public record Contribution(UUID ehrId, String composition) {
  }

  private final Set<UUID> ehrs = ConcurrentHashMap.newKeySet();
  private final List<Contribution> contributions = new CopyOnWriteArrayList<>();
  private final List<Measurement> measurements = new CopyOnWriteArrayList<>();

  @Override
  public void createEhr(UUID id) {
    ehrs.add(id);
  }

  @Override
  public boolean doesEhrExist(UUID id) {
    return ehrs.contains(id);
  }

  @Override
  public List<Measurement> findAll(GetMeasurementsCommand command) {
    return measurements.stream()
        .filter(measurement -> measurement.userId().equals(command.ehrId()))
        .toList();
  }

  @Override
  public MeasurementPage findPage(GetMeasurementsCommand command, int offset, int limit) {
    List<Measurement> all = findAll(command);
    return new MeasurementPage(all.stream().skip(offset).limit(Math.max(limit, 0)).toList(),
        all.size());
  }

  @Override
  public void createContribution(UUID ehrId, String contribution) {
    contributions.add(new Contribution(ehrId, contribution));
  }

  public void addMeasurement(Measurement measurement) {
    measurements.add(measurement);
  }

  public Set<UUID> ehrs() {
    return Set.copyOf(ehrs);
  }

  public List<Contribution> contributions() {
    return List.copyOf(contributions);
  }

  public void reset() {
    ehrs.clear();
    contributions.clear();
    measurements.clear();
  }
}
