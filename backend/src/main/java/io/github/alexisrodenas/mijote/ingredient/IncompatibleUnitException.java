package io.github.alexisrodenas.mijote.ingredient;

/** A quantity cannot be converted because the ingredient has no weight per piece or density. */
public class IncompatibleUnitException extends IllegalArgumentException {

    public IncompatibleUnitException(String ingredient, Dimension from, Dimension to) {
        super("Cannot convert %s from %s to %s".formatted(ingredient, from, to));
    }
}
