package vbsdmgcal.io.mapper;

import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.trait.Trait;

public class TraitMapper {
    public static Trait getTraitFromChar(char c) {
        return switch (c) {
            case '男' -> Race.MAN;
            case '女' -> Race.WOMAN;
            case '人' -> Race.HUMAN;
            case '神' -> Race.DIVINE;
            case '魔' -> Race.DEMON;
            case '獣' -> Race.BEAST;
            case '飛' -> Race.FLY;
            case '海' -> Race.AQUA;
            case '陸' -> Race.EARTHBORN;
            case '樹' -> Race.NATURE;
            case '竜' -> Race.DRAGON;
            case '死' -> Race.UNDEAD;
            case '器' -> Race.MECHANICAL;
            case '蟲' -> Race.INSECT;
            case '騎' -> Race.KNIGHT;
            case '炎' -> Race.FIRE;
            case '氷' -> Race.ICE;
            case '雷' -> Race.LIGHTNING;
            case '毒' -> Race.POISON;
            case '夜' -> Race.NIGHT;
            case '超' -> Race.SUPREME;
            case '全', '師', '軍' -> Race.ALL;
            case '火'-> MoonCycle.PYRO;
            case '水'-> MoonCycle.WATER;
            case '風'-> MoonCycle.WIND;
            case '土'-> MoonCycle.EARTH;
            case '光'-> MoonCycle.LIGHT;
            case '闇'-> MoonCycle.DARK;

            default -> null;
        };

    }
    public static Trait getTraitFromKanji(String skillName) {
        if (skillName == null || skillName.isEmpty()) return null;
        return getTraitFromChar(skillName.charAt(0));
    }
}
