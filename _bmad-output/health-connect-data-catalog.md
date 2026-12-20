# Health Connect Data Catalog (Verified from SDK Source)

**Verified from:** Google Maven `androidx.health.connect:connect-client` (`maven-metadata.xml` `lastUpdated: 20260826170430`), inspecting `connect-client-1.1.0-sources.jar` (latest stable) and `connect-client-1.2.0-alpha06-sources.jar` (latest alpha).

* **Stable (`1.1.0`):** **41** concrete `*Record` classes + **12** experimental `MedicalResource` (FHIR) categories.
* **Alpha (`1.2.0-alpha06`):** **42** concrete `*Record` classes (adds `ActivityIntensityRecord`).
* **Runtime capability flags (`HealthConnectFeatures.getFeatureStatus()`):** `FEATURE_READ_HEALTH_DATA_IN_BACKGROUND`, `FEATURE_READ_HEALTH_DATA_HISTORY`, `FEATURE_SKIN_TEMPERATURE`, `FEATURE_PLANNED_EXERCISE`, `FEATURE_MINDFULNESS_SESSION`, `FEATURE_PERSONAL_HEALTH_RECORD`, `FEATURE_ACTIVITY_INTENSITY`, `FEATURE_EXTENDED_DEVICE_TYPES`, `FEATURE_EXERCISE_SESSION_IMPROVEMENTS`, `FEATURE_MATCHMAKING`.

---

## 1. Activity, Workouts & Movement (13 stable + 1 alpha)

* **`StepsRecord`** (`IntervalRecord`): `count: Long` · *Aggregate:* `COUNT_TOTAL`
* **`StepsCadenceRecord`** (`SeriesRecord`): `samples: List<Sample>` (steps/min) · *Aggregates:* `RATE_AVG`, `RATE_MIN`, `RATE_MAX`
* **`DistanceRecord`** (`IntervalRecord`): `distance: Length` · *Aggregate:* `DISTANCE_TOTAL`
* **`ActiveCaloriesBurnedRecord`** (`IntervalRecord`): `energy: Energy` · *Aggregate:* `ACTIVE_CALORIES_TOTAL`
* **`TotalCaloriesBurnedRecord`** (`IntervalRecord`): `energy: Energy` · *Aggregate:* `ENERGY_TOTAL`
* **`ElevationGainedRecord`** (`IntervalRecord`): `elevation: Length` · *Aggregate:* `ELEVATION_GAINED_TOTAL`
* **`FloorsClimbedRecord`** (`IntervalRecord`): `floors: Double` · *Aggregate:* `FLOORS_CLIMBED_TOTAL`
* **`SpeedRecord`** (`SeriesRecord`): `samples: List<Sample>` · *Aggregates:* `SPEED_AVG`, `SPEED_MIN`, `SPEED_MAX`
* **`PowerRecord`** (`SeriesRecord`): `samples: List<Sample>` (watts) · *Aggregates:* `POWER_AVG`, `POWER_MIN`, `POWER_MAX`
* **`CyclingPedalingCadenceRecord`** (`SeriesRecord`): `samples: List<Sample>` (RPM) · *Aggregates:* `RPM_AVG`, `RPM_MIN`, `RPM_MAX`
* **`WheelchairPushesRecord`** (`IntervalRecord`): `count: Long` · *Aggregate:* `COUNT_TOTAL`
* **`ExerciseSessionRecord`** (`IntervalRecord`):
  * `exerciseType: Int` (**61** `EXERCISE_TYPE_*` constants)
  * `title: String?`, `notes: String?`, `rateOfPerceivedExertion: Float?`, `plannedExerciseSessionId: String?`
  * `segments: List<ExerciseSegment>` (`segmentType` across **67** `EXERCISE_SEGMENT_TYPE_*` constants, `repetitions`, `weight`, `setIndex`, `rateOfPerceivedExertion`)
  * `laps: List<ExerciseLap>` (`startTime`, `endTime`, `length`)
  * `exerciseRouteResult: ExerciseRouteResult` (`ExerciseRoute` GPS `Location` points: `time`, `latitude`, `longitude`, `horizontalAccuracy`, `verticalAccuracy`, `altitude` — requires `PERMISSION_READ_EXERCISE_ROUTES`)
  * *Aggregate:* `EXERCISE_DURATION_TOTAL`
* **`PlannedExerciseSessionRecord`** (`IntervalRecord`):
  * `hasExplicitTime: Boolean`, `exerciseType: Int`, `completedExerciseSessionId: String?`, `title: String?`, `notes: String?`
  * `blocks: List<PlannedExerciseBlock>` (`repetitions`, `description`, `steps: List<PlannedExerciseStep>` with `exerciseType`, `exercisePhase` [unknown/warmup/rest/active/cooldown/recovery], `completionGoal`, `performanceTargets`, `description`)
* **`ActivityIntensityRecord`** *(new in `1.2.0-alpha06`, `IntervalRecord`)*:
  * `activityIntensityType: Int` (`ACTIVITY_INTENSITY_TYPE_MODERATE`, `ACTIVITY_INTENSITY_TYPE_VIGOROUS`)
  * *Aggregates:* `MODERATE_DURATION_TOTAL`, `VIGOROUS_DURATION_TOTAL`, `DURATION_TOTAL`, `INTENSITY_MINUTES_TOTAL`

---

## 2. Heart, Cardio & Respiratory (5)

* **`HeartRateRecord`** (`SeriesRecord`): `samples: List<Sample>` (BPM) · *Aggregates:* `BPM_AVG`, `BPM_MIN`, `BPM_MAX`, `MEASUREMENTS_COUNT`
* **`RestingHeartRateRecord`** (`InstantaneousRecord`): `beatsPerMinute: Long` · *Aggregates:* `BPM_AVG`, `BPM_MIN`, `BPM_MAX`
* **`HeartRateVariabilityRmssdRecord`** (`InstantaneousRecord`): `heartRateVariabilityMillis: Double`
* **`Vo2MaxRecord`** (`InstantaneousRecord`): `vo2MillilitersPerMinuteKilogram: Double`, `measurementMethod: Int` (`METABOLIC_CART`, `HEART_RATE_RATIO`, `COOPER_TEST`, `MULTISTAGE_FITNESS_TEST`, `ROCKPORT_FITNESS_TEST`, `OTHER`)
* **`RespiratoryRateRecord`** (`InstantaneousRecord`): `rate: Double` (breaths/min)

---

## 3. Sleep & Mindfulness (2)

* **`SleepSessionRecord`** (`IntervalRecord`):
  * `title: String?`, `notes: String?`
  * `stages: List<Stage>` (`STAGE_TYPE_UNKNOWN`, `STAGE_TYPE_AWAKE`, `STAGE_TYPE_SLEEPING`, `STAGE_TYPE_OUT_OF_BED`, `STAGE_TYPE_LIGHT`, `STAGE_TYPE_DEEP`, `STAGE_TYPE_REM`, `STAGE_TYPE_AWAKE_IN_BED`)
  * *Aggregate:* `SLEEP_DURATION_TOTAL`
* **`MindfulnessSessionRecord`** (`IntervalRecord`):
  * `mindfulnessSessionType: Int` (`UNKNOWN`, `MEDITATION`, `BREATHING`, `MUSIC`, `MOVEMENT`, `UNGUIDED`), `title: String?`, `notes: String?`
  * *Aggregate:* `MINDFULNESS_DURATION_TOTAL`

---

## 4. Body Measurements & Composition (7)

* **`WeightRecord`** (`InstantaneousRecord`): `weight: Mass` · *Aggregates:* `WEIGHT_AVG`, `WEIGHT_MIN`, `WEIGHT_MAX`
* **`HeightRecord`** (`InstantaneousRecord`): `height: Length` · *Aggregates:* `HEIGHT_AVG`, `HEIGHT_MIN`, `HEIGHT_MAX`
* **`BodyFatRecord`** (`InstantaneousRecord`): `percentage: Percentage`
* **`LeanBodyMassRecord`** (`InstantaneousRecord`): `mass: Mass`
* **`BoneMassRecord`** (`InstantaneousRecord`): `mass: Mass`
* **`BodyWaterMassRecord`** (`InstantaneousRecord`): `mass: Mass`
* **`BasalMetabolicRateRecord`** (`InstantaneousRecord`): `basalMetabolicRate: Power` · *Aggregate:* `BASAL_CALORIES_TOTAL`

---

## 5. Vitals & Clinical Biometrics (5)

* **`BloodPressureRecord`** (`InstantaneousRecord`): `systolic: Pressure`, `diastolic: Pressure`, `bodyPosition: Int`, `measurementLocation: Int` · *Aggregates:* `SYSTOLIC_AVG/MIN/MAX`, `DIASTOLIC_AVG/MIN/MAX`
* **`OxygenSaturationRecord`** (`InstantaneousRecord`): `percentage: Percentage` (SpO2)
* **`BloodGlucoseRecord`** (`InstantaneousRecord`): `level: BloodGlucose`, `specimenSource: Int` (`INTERSTITIAL_FLUID`, `CAPILLARY_BLOOD`, `PLASMA`, `SERUM`, `TEARS`, `WHOLE_BLOOD`, `UNKNOWN`), `mealType: Int`, `relationToMeal: Int` (`GENERAL`, `FASTING`, `BEFORE_MEAL`, `AFTER_MEAL`, `UNKNOWN`)
* **`BodyTemperatureRecord`** (`InstantaneousRecord`): `temperature: Temperature`, `measurementLocation: Int`
* **`SkinTemperatureRecord`** (`IntervalRecord`): `deltas: List<Delta>`, `baseline: Temperature?`, `measurementLocation: Int` (`FINGER`, `TOE`, `WRIST`, `UNKNOWN`) · *Aggregates:* `TEMPERATURE_DELTA_AVG`, `TEMPERATURE_DELTA_MIN`, `TEMPERATURE_DELTA_MAX`

---

## 6. Nutrition & Hydration (2)

* **`HydrationRecord`** (`IntervalRecord`): `volume: Volume` · *Aggregate:* `VOLUME_TOTAL`
* **`NutritionRecord`** (`IntervalRecord`): `name: String?`, `mealType: Int` (`BREAKFAST`, `LUNCH`, `DINNER`, `SNACK`, `UNKNOWN`), plus **42** optional nutrient fields & matching `*_TOTAL` aggregates:
  * **Energy & Macros:** `energy`, `energyFromFat`, `protein`, `totalCarbohydrate`, `totalFat`, `saturatedFat`, `unsaturatedFat`, `monounsaturatedFat`, `polyunsaturatedFat`, `transFat`, `dietaryFiber`, `sugar`, `cholesterol`
  * **Caffeine & Micronutrients:** `caffeine`, `biotin`, `calcium`, `chloride`, `chromium`, `copper`, `folate`, `folicAcid`, `iodine`, `iron`, `magnesium`, `manganese`, `molybdenum`, `niacin`, `pantothenicAcid`, `phosphorus`, `potassium`, `riboflavin`, `selenium`, `sodium`, `thiamin`, `vitaminA`, `vitaminB6`, `vitaminB12`, `vitaminC`, `vitaminD`, `vitaminE`, `vitaminK`, `zinc`

---

## 7. Cycle & Reproductive Health (7)

* **`MenstruationPeriodRecord`** (`IntervalRecord`): `startTime`–`endTime`
* **`MenstruationFlowRecord`** (`InstantaneousRecord`): `flow: Int` (`FLOW_UNKNOWN`, `FLOW_LIGHT`, `FLOW_MEDIUM`, `FLOW_HEAVY`)
* **`BasalBodyTemperatureRecord`** (`InstantaneousRecord`): `temperature: Temperature`, `measurementLocation: Int`
* **`OvulationTestRecord`** (`InstantaneousRecord`): `result: Int` (`POSITIVE`, `HIGH`, `NEGATIVE`, `INCONCLUSIVE`)
* **`CervicalMucusRecord`** (`InstantaneousRecord`): `appearance: Int` (`DRY`, `STICKY`, `CREAMY`, `WATERY`, `EGG_WHITE`, `UNUSUAL`, `UNKNOWN`), `sensation: Int` (`LIGHT`, `MEDIUM`, `HEAVY`, `UNKNOWN`)
* **`IntermenstrualBleedingRecord`** (`InstantaneousRecord`): `time`, `zoneOffset`
* **`SexualActivityRecord`** (`InstantaneousRecord`): `protectionUsed: Int` (`PROTECTED`, `UNPROTECTED`, `UNKNOWN`)

---

## 8. Experimental Personal Health Records (Medical / FHIR)

Under `@ExperimentalPersonalHealthRecordApi` (`FEATURE_PERSONAL_HEALTH_RECORD`):
* **`MedicalDataSource`**: `id`, `packageName`, `fhirBaseUri`, `displayName`, `fhirVersion`, `lastDataUpdateTime`
* **`MedicalResource`**: `id: MedicalResourceId`, `dataSourceId`, `fhirVersion`, `fhirResource: FhirResource` (`type`, `id`, `data`)
* **12 Categories (`MEDICAL_RESOURCE_TYPE_*`):** `VACCINES`, `ALLERGIES_INTOLERANCES`, `PREGNANCY`, `SOCIAL_HISTORY`, `VITAL_SIGNS`, `LABORATORY_RESULTS`, `CONDITIONS`, `PROCEDURES`, `MEDICATIONS`, `PERSONAL_DETAILS`, `PRACTITIONER_DETAILS`, `VISITS`
* **14 `FhirResource` Types:** `IMMUNIZATION`, `ALLERGY_INTOLERANCE`, `OBSERVATION`, `CONDITION`, `PROCEDURE`, `MEDICATION`, `MEDICATION_REQUEST`, `MEDICATION_STATEMENT`, `PATIENT`, `PRACTITIONER`, `PRACTITIONER_ROLE`, `ENCOUNTER`, `LOCATION`, `ORGANIZATION`

---

## 9. Metadata & Device Attribution (Every Record)

* **`Metadata`**: `id`, `dataOrigin.packageName`, `lastModifiedTime`, `clientRecordId`, `clientRecordVersion`, `device: Device?`, `recordingMethod` (`RECORDING_METHOD_UNKNOWN`, `RECORDING_METHOD_ACTIVELY_RECORDED`, `RECORDING_METHOD_AUTOMATICALLY_RECORDED`, `RECORDING_METHOD_MANUAL_ENTRY`)
* **`Device`**: `manufacturer`, `model`, `type` (`TYPE_UNKNOWN`, `TYPE_WATCH`, `TYPE_PHONE`, `TYPE_SCALE`, `TYPE_RING`, `TYPE_HEAD_MOUNTED`, `TYPE_FITNESS_BAND`, `TYPE_CHEST_STRAP`, `TYPE_SMART_DISPLAY`, `TYPE_CONSUMER_MEDICAL_DEVICE`, `TYPE_GLASSES`, `TYPE_HEARABLE`, `TYPE_FITNESS_MACHINE`, `TYPE_FITNESS_EQUIPMENT`, `TYPE_PORTABLE_COMPUTER`, `TYPE_METER`)

---

## 10. Special Access & Route Permissions

* `PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND`
* `PERMISSION_READ_HEALTH_DATA_HISTORY`
* `PERMISSION_READ_EXERCISE_ROUTES` / `PERMISSION_WRITE_EXERCISE_ROUTE`
* `PERMISSION_WRITE_MEDICAL_DATA` + 12 `PERMISSION_READ_MEDICAL_DATA_*` constants
