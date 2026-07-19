package com.medical.health.entity;

/**
 * Type of stock movement recorded in the append-only stock ledger.
 *
 * <p>Each type carries the sign it applies to the recorded quantity. {@link #ADJUSTMENT} is the
 * only signed type: a physical stock-count correction may move the balance in either direction,
 * so the caller supplies an already-signed quantity.</p>
 */
public enum StockMovementType {

    RECEIPT(1),
    TRANSFER_IN(1),
    ISSUE(-1),
    TRANSFER_OUT(-1),
    RETURN_TO_SUPPLIER(-1),
    DAMAGE(-1),
    ADJUSTMENT(0);

    private final int sign;

    StockMovementType(int sign) {
        this.sign = sign;
    }

    /**
     * @return {@code 1} for inbound movements, {@code -1} for outbound, {@code 0} when the caller
     * supplies a signed quantity.
     */
    public int getSign() {
        return sign;
    }

    /**
     * @return {@code true} when the caller is responsible for the sign of the quantity.
     */
    public boolean isCallerSigned() {
        return sign == 0;
    }

    /**
     * Applies this movement's direction to an absolute quantity.
     *
     * @param quantity absolute quantity for directional types, signed quantity for {@link #ADJUSTMENT}
     * @return the signed delta to store in the ledger
     */
    public int toDelta(int quantity) {
        return isCallerSigned() ? quantity : Math.abs(quantity) * sign;
    }
}
