package net.ekotsk.misc;

import java.util.HashSet;
import java.util.Set;

public class HeraldryRegistry {
    static Set<String> HERALDRY = new HashSet<>(Set.of(
            "arrows",
            "arryn",
            "beacon",
            "bonehand",
            "bright_sun",
            "carried_shield",
            "dornish_sun",
            "fallen_star",
            "fish",
            "grape",
            "hightower",
            "horn",
            "kraken",
            "lannister",
            "moons",
            "quarters",
            "rose",
            "scythe",
            "seahorse",
            "spear",
            "stag",
            "stark",
            "suns",
            "sword",
            "targaryen",
            "weirwood",
            "seven",
            "wyl",
            "prancing_horse",
            "shield",
            "horse_head",
            "circles",
            "hog",
            "hunter",
            "two_towers",
            "three_towers",
            "apple",
            "hives",
            "wolf",
            "fist",
            "flaying_cross",
            "flayed_man",
            "lizard",
            "lilies",
            "bolton",
            "bloodfield",
            "woman",
            "hair",
            "ribbon",
            "mermaid",
            "bear",
            "crabs",
            "nightingale",
            "three_ravens",
            "three_hearts",
            "bat",
            "three_bats",
            "bottom_wave",
            "middle_wave",
            "acorns",
            "crown",
            "jumping_fish",
            "diamonds",
            "tides",
            "inverted_chevron",
            "three_circles",
            "ten_circles",
            "three_chevronels",
            "unicorn",
            "bittersteel",
            "bloodraven",
            "duncan"
            ));

    public static void register(String name) {
        HERALDRY.add(name);
    }

    public static boolean isRegistered(String name) {
        return HERALDRY.contains(name);
    }
}
