package io.github.alexisrodenas.mijote.ingredient;

/**
 * Converts quantities between units, using an ingredient's weight per piece or density
 * when the dimensions differ (2 onions → 220 g, 2 tablespoons of oil → 27.6 g).
 */
public final class Quantities {

    private Quantities() {
    }

    /** Amount in the ingredient's base unit (g, ml or pieces, depending on its dimension). */
    public static double toBase(Ingredient ingredient, double quantity, Unit unit) {
        return convert(quantity * unit.toBase(), unit.dimension(), ingredient);
    }

    /** Amount of {@code unit} equivalent to {@code base} base units of the ingredient. */
    public static double fromBase(Ingredient ingredient, double base, Unit unit) {
        double inIngredientDimension = convertBetween(base, ingredient.getDimension(), unit.dimension(), ingredient);
        return inIngredientDimension / unit.toBase();
    }

    public static boolean canConvert(Ingredient ingredient, Unit unit) {
        Dimension from = unit.dimension();
        Dimension to = ingredient.getDimension();
        return from == to || (factorToGrams(from, ingredient) != null && factorToGrams(to, ingredient) != null);
    }

    private static double convert(double amount, Dimension from, Ingredient ingredient) {
        return convertBetween(amount, from, ingredient.getDimension(), ingredient);
    }

    private static double convertBetween(double amount, Dimension from, Dimension to, Ingredient ingredient) {
        if (from == to) {
            return amount;
        }
        Double fromFactor = factorToGrams(from, ingredient);
        Double toFactor = factorToGrams(to, ingredient);
        if (fromFactor == null || toFactor == null) {
            throw new IncompatibleUnitException(ingredient.getName(), from, to);
        }
        return amount * fromFactor / toFactor;
    }

    /** Grams in one base unit of the dimension, or null when the ingredient does not say. */
    private static Double factorToGrams(Dimension dimension, Ingredient ingredient) {
        return switch (dimension) {
            case MASS -> 1.0;
            case VOLUME -> ingredient.getGramsPerMl();
            case COUNT -> ingredient.getGramsPerPiece();
        };
    }
}
