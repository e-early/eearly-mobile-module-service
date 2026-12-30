package si.result.eearly.test;

import java.util.UUID;
import si.result.eearly.domain.enums.MeasurementSubTypeEnum;
import si.result.eearly.domain.enums.MeasurementTypeEnum;
import si.result.eearly.domain.measurement.MeasurementType;

/**
 * The measurement types seeded by the core migrations, with their fixed ids, and a plausible value
 * for test data.
 */
public enum CoreMeasurementType {
  BLOOD_PRESSURE_SYSTOLIC("284d6135-7855-47df-8249-47c1b5fcf400", MeasurementTypeEnum.BLOOD_PRESSURE,
      MeasurementSubTypeEnum.SYSTOLIC, 0, 300, "mmHg", "openEHR-EHR-OBSERVATION.blood_pressure.v2", 120),
  BLOOD_PRESSURE_DIASTOLIC("72919030-dba7-456f-86f3-d1cbdfee364a", MeasurementTypeEnum.BLOOD_PRESSURE,
      MeasurementSubTypeEnum.DIASTOLIC, 0, 300, "mmHg", "openEHR-EHR-OBSERVATION.blood_pressure.v2", 80),
  BLOOD_GLUCOSE("6ccdbacd-6da2-4aea-bd04-6a2f4ef3cb8b", MeasurementTypeEnum.BLOOD_GLUCOSE,
      0, 200, "mmol/L", "openEHR-EHR-OBSERVATION.lab_test-blood_glucose.v1", 5.5),
  BODY_WEIGHT("e75ebc14-8586-4f2f-84dd-178b99bb119a", MeasurementTypeEnum.BODY_WEIGHT,
      0, 500, "kg", "openEHR-EHR-OBSERVATION.body_weight.v2", 70),
  BODY_HEIGHT("27d77908-3302-4012-a371-1941fe019d29", MeasurementTypeEnum.BODY_HEIGHT,
      50, 300, "cm", "openEHR-EHR-OBSERVATION.height.v2", 170),
  HEART_RATE("3d51f149-4eb2-42af-b217-8f5a754968eb", MeasurementTypeEnum.HEART_RATE,
      0, 255, "BPM", "openEHR-EHR-OBSERVATION.pulse.v2", 70),
  OXYGEN_SATURATION("0ecc92b4-dd67-4ed0-952d-cbbd05026332", MeasurementTypeEnum.OXYGEN_SATURATION,
      0, 100, "%", "openEHR-EHR-OBSERVATION.pulse_oximetry.v1", 98),
  HEART_RATE_VARIABILITY("4a992791-93cb-4367-af53-00613632bc54",
      MeasurementTypeEnum.HEART_RATE_VARIABILITY, 0, 110, "ms",
      "openEHR-EHR-OBSERVATION.eearly_heart_rate_variability.v0", 50),
  STRESS_LEVEL("d2f0d81a-57b0-4594-a6d4-e7704a705e0b", MeasurementTypeEnum.STRESS_LEVEL,
      0, 100, "", "openEHR-EHR-OBSERVATION.eearly_stress_level.v0", 30),
  GLUCOSE_VARIABILITY("997417d6-f394-40a6-b919-4626ee04f985", MeasurementTypeEnum.GLUCOSE_VARIABILITY,
      0, 70, "%", "openEHR-EHR-OBSERVATION.eearly_glucose_variability.v0", 20),
  BODY_TEMPERATURE("e305a596-a6e0-487b-8998-322859b007b2", MeasurementTypeEnum.BODY_TEMPERATURE,
      30, 45, "°C", "openEHR-EHR-OBSERVATION.body_temperature.v2", 36.6),
  BODY_IMPEDANCE("d54dbf39-7158-4031-adfe-0f23ee093d9b", MeasurementTypeEnum.BODY_IMPEDANCE,
      0, 5000, "Ohm", CoreMeasurementType.BODY_COMPOSITION, 500),
  BODY_MASS_INDEX("8bb65a42-4bf4-466e-a512-b209dd768b3a", MeasurementTypeEnum.BODY_MASS_INDEX,
      0, 1000, "kg/m2", "openEHR-EHR-OBSERVATION.body_mass_index.v2", 24),
  FAT_FREE_MASS("e0eaaed2-c725-4105-8999-8ea2bddebdac", MeasurementTypeEnum.FAT_FREE_MASS,
      0, 1000, "kg", CoreMeasurementType.BODY_COMPOSITION, 55),
  FAT_MASS("5566a04f-c95b-4204-ad41-13d95b9f4398", MeasurementTypeEnum.FAT_MASS,
      0, 1000, "kg", CoreMeasurementType.BODY_COMPOSITION, 15),
  BODY_FAT_PERCENTAGE("96538a2b-52cd-424d-ab04-dc2ab29caf83", MeasurementTypeEnum.BODY_FAT_PERCENTAGE,
      0, 100, "%", CoreMeasurementType.BODY_COMPOSITION, 22),
  BODY_WATER_PERCENTAGE("7dbc5297-75da-48dc-afda-508dd583e5ba",
      MeasurementTypeEnum.BODY_WATER_PERCENTAGE, 0, 100, "%", CoreMeasurementType.BODY_COMPOSITION, 55),
  SKELETAL_MUSCLE_MASS("c9287255-9d85-4bb0-9e27-11f9dfc7b76d",
      MeasurementTypeEnum.SKELETAL_MUSCLE_MASS, 0, 1000, "kg", CoreMeasurementType.BODY_COMPOSITION, 30),
  BASAL_METABOLIC_RATE("062d839c-64e7-4f09-ac35-1ad1143d4627",
      MeasurementTypeEnum.BASAL_METABOLIC_RATE, 0, 20000, "kcal/d",
      CoreMeasurementType.BODY_COMPOSITION, 1600),
  FAT_FREE_MASS_PERCENTAGE("827664ef-d46e-4ee9-bfed-8fbc5c01dd7d",
      MeasurementTypeEnum.FAT_FREE_MASS_PERCENTAGE, 0, 100, "%",
      CoreMeasurementType.BODY_COMPOSITION, 78),
  SKELETAL_MUSCLE_MASS_PERCENTAGE("239c6bf6-8f1d-4e21-afd0-3fd35822d35b",
      MeasurementTypeEnum.SKELETAL_MUSCLE_MASS_PERCENTAGE, 0, 100, "%",
      CoreMeasurementType.BODY_COMPOSITION, 42),
  BODY_WATER_MASS("bd9b1917-3dd4-4f3a-8a03-28705b980627", MeasurementTypeEnum.BODY_WATER_MASS,
      0, 1000, "kg", CoreMeasurementType.BODY_COMPOSITION, 38);

  private static final String BODY_COMPOSITION =
      "openEHR-EHR-OBSERVATION.eearly_body_composition.v0";

  private final UUID id;
  private final MeasurementTypeEnum type;
  private final MeasurementSubTypeEnum subType;
  private final double minValue;
  private final double maxValue;
  private final String unit;
  private final String observationId;
  private final double typicalValue;

  CoreMeasurementType(String id, MeasurementTypeEnum type, double minValue, double maxValue,
      String unit, String observationId, double typicalValue) {
    this(id, type, MeasurementSubTypeEnum.UNKNOWN_MEASUREMENT_SUB_TYPE, minValue, maxValue, unit,
        observationId, typicalValue);
  }

  CoreMeasurementType(String id, MeasurementTypeEnum type, MeasurementSubTypeEnum subType,
      double minValue, double maxValue, String unit, String observationId, double typicalValue) {
    this.id = UUID.fromString(id);
    this.type = type;
    this.subType = subType;
    this.minValue = minValue;
    this.maxValue = maxValue;
    this.unit = unit;
    this.observationId = observationId;
    this.typicalValue = typicalValue;
  }

  public UUID id() {
    return id;
  }

  public double typicalValue() {
    return typicalValue;
  }

  /** A new detached entity equal to the seeded row, usable as a JPA reference. */
  public MeasurementType reference() {
    MeasurementType reference = new MeasurementType();
    reference.setId(id);
    reference.setMeasurementType(type);
    reference.setMeasurementSubType(subType);
    reference.setMinValue(minValue);
    reference.setMaxValue(maxValue);
    reference.setUnit(unit);
    reference.setObservationId(observationId);
    return reference;
  }
}
