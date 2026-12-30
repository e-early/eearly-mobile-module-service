package si.result.eearly.test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import si.result.eearly.domain.enums.MeasurementMode;
import si.result.eearly.domain.measurement.CreateMeasurementCommand;

/**
 * Builds measurement commands for a patient: by default a heart rate with its typical value,
 * measured now, entered manually (no device), in a new batch.
 */
public final class MeasurementBuilder {

  private final UUID userId;
  private CoreMeasurementType type = CoreMeasurementType.HEART_RATE;
  private Double value;
  private OffsetDateTime measuredAt = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS);
  private UUID deviceId;
  private UUID batchId = UUID.randomUUID();

  private MeasurementBuilder(UUID userId) {
    this.userId = userId;
  }

  public static MeasurementBuilder measurement(UUID userId) {
    return new MeasurementBuilder(userId);
  }

  public MeasurementBuilder type(CoreMeasurementType type) {
    this.type = type;
    return this;
  }

  public MeasurementBuilder value(double value) {
    this.value = value;
    return this;
  }

  public MeasurementBuilder measuredAt(OffsetDateTime measuredAt) {
    this.measuredAt = measuredAt;
    return this;
  }

  public MeasurementBuilder deviceId(UUID deviceId) {
    this.deviceId = deviceId;
    return this;
  }

  public MeasurementBuilder batchId(UUID batchId) {
    this.batchId = batchId;
    return this;
  }

  public CreateMeasurementCommand build() {
    return command(type, value == null ? type.typicalValue() : value, MeasurementMode.SINGLE);
  }

  /**
   * One command per type, all in the same batch and at the same time, each with its typical value;
   * {@link #type} and {@link #value} are ignored. For example systolic and diastolic pressure.
   */
  public List<CreateMeasurementCommand> batch(CoreMeasurementType... types) {
    return Arrays.stream(types)
        .map(each -> command(each, each.typicalValue(), MeasurementMode.BATCH))
        .toList();
  }

  private CreateMeasurementCommand command(CoreMeasurementType commandType, double commandValue,
      MeasurementMode mode) {
    return new CreateMeasurementCommand(measuredAt, commandType.id().toString(), commandValue,
        deviceId == null ? "" : deviceId.toString(), userId.toString(), 1, batchId.toString(),
        mode.getValue());
  }
}
