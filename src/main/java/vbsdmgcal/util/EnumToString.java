package vbsdmgcal.util;

public final class EnumToString {
    public static String convert(String constantName) {
        StringBuilder sb = new StringBuilder(constantName.length());
        boolean capitalizeNext = true;
        for (char ch : constantName.toCharArray()) {
            if (ch == '_') {
                sb.append(' ');
                capitalizeNext = true;
            } else {
                sb.append(capitalizeNext ? Character.toUpperCase(ch) : Character.toLowerCase(ch));
                capitalizeNext = false;
            }
        }
        return sb.toString();
    }
}
