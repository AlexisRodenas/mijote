package io.github.alexisrodenas.mijote.ingredient;

/**
 * Units used in recipes, in the pantry and on shopping lists.
 * Each unit belongs to a {@link Dimension} and converts to that dimension's base unit
 * (grams, millilitres or pieces).
 */
public enum Unit {
    G(Dimension.MASS, 1),
    KG(Dimension.MASS, 1000),
    PINCH(Dimension.MASS, 0.5),
    ML(Dimension.VOLUME, 1),
    CL(Dimension.VOLUME, 10),
    L(Dimension.VOLUME, 1000),
    TSP(Dimension.VOLUME, 5),    // teaspoon
    TBSP(Dimension.VOLUME, 15),  // tablespoon
    PIECE(Dimension.COUNT, 1);

    private final Dimension dimension;
    private final double toBase;

    Unit(Dimension dimension, double toBase) {
        this.dimension = dimension;
        this.toBase = toBase;
    }

    public Dimension dimension() {
        return dimension;
    }

    /** How many base units (g, ml or pieces) one of this unit is worth. */
    public double toBase() {
        return toBase;
    }

    public static Unit baseOf(Dimension dimension) {
        return switch (dimension) {
            case MASS -> G;
            case VOLUME -> ML;
            case COUNT -> PIECE;
        };
    }
}
