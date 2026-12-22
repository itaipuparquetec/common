package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * The module turned on the events of the Hubti ({@code hubti.events.enabled=true}) without the table {@code outbox} in
 * its schema. The module does not start: without the table, no event of the module would be written.
 */
public class MissingOutboxTableException extends IllegalStateException {

    static final String SCRIPT = "hubti-events/outbox.sql";
    static final String SCRIPT_URL = "https://git.itaipuparquetec.org.br/desenvolvimento-corporativo/java-common/-/blob/main/src/main/resources/"
            + SCRIPT;
    static final String MIGRATIONS = "src/main/resources/db/migrations";

    public MissingOutboxTableException() {
        super("Invalid configuration 'hubti.events.enabled=true': the table 'outbox' does not exist in the schema of the module, expected it created by "
                + "a migration of the module with the script '" + SCRIPT + "' of the java-common (" + SCRIPT_URL + ")");
    }

    static String howToCreateTheTable() {
        return "Copy the script '" + SCRIPT + "' of the java-common (inside the jar of the java-common, or " + SCRIPT_URL + ") into a new "
                + "Flyway migration of the module, in " + MIGRATIONS + " (e.g. 202612221200__CREATE_OUTBOX.sql, with a version that no other "
                + "migration uses), and start the module again. Or turn off the events of the Hubti with hubti.events.enabled=false.";
    }
}
