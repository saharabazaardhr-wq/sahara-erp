package in.saharabazaar.erp.common;

/**
 * Mirrors the PostgreSQL named enum core.master_status.
 * Labels MUST match the DB enum exactly (mapped via @JdbcTypeCode NAMED_ENUM).
 */
public enum MasterStatus {
    ACTIVE,
    INACTIVE,
    BLOCKED,
    DISCONTINUED
}
