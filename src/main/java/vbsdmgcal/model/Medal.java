package vbsdmgcal.model;

public record Medal(String name, int rarity) {
    public static int getMaxTitleRank(char growth) {
        return switch (Character.toUpperCase(growth)) {
            case 'F' -> 1;
            case 'E' -> 2;
            case 'D' -> 3;
            case 'C' -> 4;
            case 'B'-> 5;
            default -> 99;
        };
    }
}
