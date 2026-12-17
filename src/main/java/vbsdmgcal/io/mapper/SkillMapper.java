package vbsdmgcal.io.mapper;

import vbsdmgcal.model.skill.Skill;

public class SkillMapper {

    public static Skill getSkillFromName(String jpName) {
        if (jpName == null || jpName.isEmpty()) return null;

        return switch (jpName) {
            case "遠隔攻撃" -> Skill.RANGED_ATTACK;
            case "側面攻撃" -> Skill.FLANK_ATTACK;
            case "貫通攻撃" -> Skill.PIERCE_ATTACK;
            case "扇形攻撃" -> Skill.WIDE_ATTACK;
            case "十字攻撃" -> Skill.CROSS_ATTACK;
            case "全域攻撃" -> Skill.ALL_ATTACK;
            case "軍団攻撃" -> Skill.LEGION_ATTACK;
            case "集約攻撃" -> Skill.FOCUSED_ATTACK;
            case "挑発行為" -> Skill.TAUNT;
            case "カブト割" -> Skill.HELMET_SPLIT;
            case "次元斬撃" -> Skill.DIMENSIONAL_SLASH;
            case "必殺増加" -> Skill.CRITICAL_BOOST;
            case "致命必殺" -> Skill.LETHAL_CRITICAL;
            case "全力攻撃" -> Skill.MAX_POWER_ATTACK;
            case "確率追撃" -> Skill.ADDED_ATTACK;
            case "暴走攻撃" -> Skill.RAMPAGE_ATTACK;
            case "多段攻撃" -> Skill.MULTI_ATTACK;
            case "無効喰い" -> Skill.NULL_DEVOUR;
            case "乾坤一擲" -> Skill.FINAL_GAMBIT;
            case "心核穿ち" -> Skill.HEART_PIERCE;
            case "巨人狩り" -> Skill.GIANT_SLAY;
            case "反撃耐性" -> Skill.COUNTER_RESIST;
            case "反撃倍加" -> Skill.COUNTER_AMP;
            case "攻撃布陣" -> Skill.ATTACK_FORMATION;
            case "速度布陣" -> Skill.SPEED_FORMATION;
            case "防御布陣" -> Skill.DEFENSE_FORMATION;
            case "攻撃指揮" -> Skill.ATTACK_COMMAND;
            case "速度指揮" -> Skill.SPEED_COMMAND;
            case "防御指揮" -> Skill.DEFENSE_COMMAND;
            case "攻撃支配" -> Skill.ATTACK_DOMINATE;
            case "速度支配" -> Skill.SPEED_DOMINATE;
            case "防御支配" -> Skill.DEFENSE_DOMINATE;
            case "運命改変" -> Skill.FATE_ALTER;
            case "狂奔の牙" -> Skill.WILD_FANG;
            case "加速進化" -> Skill.EVOLVE;
            case "英雄覇気" -> Skill.HEROIC_AURA;
            case "狂戦士化" -> Skill.BERSERK;
            case "武具研磨" -> Skill.EQUIPMENT_BOOST;
            case "死の軍勢" -> Skill.CURSED_ONES;
            case "血の起源" -> Skill.PURE_BLOOD;
            case "竜歌覚醒" -> Skill.DRAGON_SONG;
            case "竜歌共鳴" -> Skill.DRAGON_RESONANCE;
            case "夜戦適応" -> Skill.NIGHT_ADAPTED;
            case "日中適応" -> Skill.SUN_ADAPTED;
            case "夜行生物" -> Skill.NOCTURNAL;
            case "太陽信仰" -> Skill.SUN_WORSHIP;
            case "専守防衛" -> Skill.DEFENSE_ONLY;
            case "堅守体躯" -> Skill.HARDY_PHYSIQUE;
            case "神魔体躯" -> Skill.GODLY_PHYSIQUE;
            case "矮小体躯" -> Skill.TINY_PHYSIQUE;
            case "特攻防御" -> Skill.SLAYER_DEFENSE;
            case "無形体躯" -> Skill.INTANGIBLE_BODY;
            case "必殺耐性" -> Skill.CRITICAL_RESIST;
            case "致命耐性" -> Skill.LETHAL_RESIST;
            case "次元障壁" -> Skill.DIMENSIONAL_BARRIER;
            case "パリング" -> Skill.PARRY;
            case "イベイド" -> Skill.EVADE;
            case "ブロック" -> Skill.BLOCK;
            case "至高の盾" -> Skill.DEFENSE_SPECIALIST;
            case "遠隔無効" -> Skill.RANGED_NULL;
            case "竜鱗守護" -> Skill.DRAGON_SCALE;
            case "攻撃弱体" -> Skill.SAP_ATTACK;
            case "防御弱体" -> Skill.SAP_DEFENSE;
            case "速度弱体" -> Skill.SAP_SPEED;
            case "吸血攻撃" -> Skill.VAMPIRIC_ATTACK;
            case "異常耐性" -> Skill.RESIST_AILMENT;
            case "反撃異常" -> Skill.COUNTER_AILMENT;
            case "精神遮断" -> Skill.MENTAL_BLOCK;
            case "勇猛果敢" -> Skill.BRAVEHEART;
            case "複数異常" -> Skill.MULTI_AILMENT;
            case "貫通無効" -> Skill.PIERCE_NULL;
            case "扇形無効" -> Skill.WIDE_NULL;
            case "十字無効" -> Skill.CROSS_NULL;
            case "全域無効" -> Skill.ALL_NULL;
            case "包囲無効" -> Skill.SURROUND_NULL;
            default -> null;
        };
    }
}