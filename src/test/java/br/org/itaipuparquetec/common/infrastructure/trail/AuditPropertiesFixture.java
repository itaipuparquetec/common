package br.org.itaipuparquetec.common.infrastructure.trail;

public final class AuditPropertiesFixture {
   private AuditPropertiesFixture() {
   }

   public static AuditProperties withCleartext(boolean publicData, boolean internal, boolean confidential) {
      return new AuditProperties(true, "salt", new AuditProperties.Cleartext(publicData, internal, confidential), false, (String)null);
   }
}
