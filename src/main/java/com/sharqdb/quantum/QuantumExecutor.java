package com.sharqdb.quantum;

/**
 * Interface for executing quantum CMP circuits.
 */
public interface QuantumExecutor {

    /**
     * Executes a quantum CMP circuit comparing two bit arrays.
     *
     * @param queryBits  the search query encoded as a boolean array
     * @param dataBits   the row data encoded as a boolean array
     * @return a value between 0.0 and 1.0 representing match confidence
     */
    double executeCmp(boolean[] queryBits, boolean[] dataBits);

    /**
     * Executes a CMP circuit with a specific template.
     * Default implementation delegates to executeCmp (ignoring template).
     */
    default double executeCmp(boolean[] queryBits, boolean[] dataBits, TemplateEngine.Template template) {
        return executeCmp(queryBits, dataBits);
    }

    /**
     * Returns a human-readable name for this executor.
     */
    String getName();
}
