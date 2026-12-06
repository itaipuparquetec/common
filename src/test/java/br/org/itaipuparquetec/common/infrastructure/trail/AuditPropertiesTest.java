package br.org.itaipuparquetec.common.infrastructure.trail;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class AuditPropertiesTest {
   AuditPropertiesTest() {
   }

   @ParameterizedTest
   @CsvSource({"PUBLIC, true, true, true, NONE", "PUBLIC, false, true, true, REDACT", "INTERNAL, true, true, true, NONE", "INTERNAL, true, false, true, REDACT", "CONFIDENTIAL, true, true, true, NONE", "CONFIDENTIAL, true, true, false, PSEUDONYMIZE"})
   void shouldResolveTheStrategyOfEachClassificationFromTheCleartextFlags(DataClassification classification, boolean publicData, boolean internal, boolean confidential, MaskingStrategy expected) {
      AuditProperties properties = propertiesWith(publicData, internal, confidential);
      MaskingStrategy strategy = properties.resolveStrategy(classification);
      Assertions.assertThat(strategy).isEqualTo(expected);
   }

   @ParameterizedTest
   @EnumSource(
      value = DataClassification.class,
      names = {"SENSITIVE"}
   )
   void shouldAlwaysRedactSensitiveDataEvenWhenEveryCleartextFlagIsOn(DataClassification classification) {
      AuditProperties properties = propertiesWith(true, true, true);
      MaskingStrategy strategy = properties.resolveStrategy(classification);
      Assertions.assertThat(strategy).isEqualTo(MaskingStrategy.REDACT);
   }

   private static AuditProperties propertiesWith(boolean publicData, boolean internal, boolean confidential) {
      return AuditPropertiesFixture.withCleartext(publicData, internal, confidential);
   }
}
