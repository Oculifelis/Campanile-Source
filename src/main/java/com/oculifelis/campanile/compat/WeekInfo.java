package com.oculifelis.campanile.compat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JEI info pages for the content added week by week: lang key {@code info.campanile.<key>} to the items it covers. */
final class WeekInfo {
    static final Map<String, List<String>> PAGES = new LinkedHashMap<>();

    static {
        PAGES.put("mounts", List.of("oak_yoke", "iron_bell_stand"));
        PAGES.put("clappers", List.of("bone_clapper", "felt_clapper", "quartz_clapper", "amethyst_striker"));
        PAGES.put("hearth", List.of("hearth_bell", "waxed_cord"));
        PAGES.put("brazing", List.of("brazing_flux", "solder_wire"));
        PAGES.put("tassels", List.of("silk_tassel", "tassel_loom"));
        PAGES.put("rattle", List.of("watchmans_rattle", "brass_clacker"));
        PAGES.put("harmonica", List.of("glass_harmonica", "wet_finger_cloth"));
        PAGES.put("ropes", List.of("belfry_rope", "guide_pulley", "rope_cleat"));
        PAGES.put("tidebell", List.of("tidebell"));
        PAGES.put("collar", List.of("shepherds_collar", "pasture_post"));
        PAGES.put("door_chime", List.of("door_chime"));
        PAGES.put("pitch_pipe", List.of("pitch_pipe", "reed_strip"));
        PAGES.put("carillon", List.of("carillon_frame"));
        PAGES.put("mourning_toll", List.of("iron_knell"));
        PAGES.put("storm_bell", List.of("storm_bell"));
        PAGES.put("masters_hammer", List.of("masters_hammer"));
        PAGES.put("processional_staff", List.of("processional_staff"));
        PAGES.put("grand_belfry_crown", List.of("grand_belfry_crown"));
        PAGES.put("dinner_bell", List.of("dinner_bell"));
        PAGES.put("resonance_soundboard", List.of("resonance_soundboard", "acoustic_wedges"));
        PAGES.put("foundry", List.of("casting_crucible", "clay_mold_blank", "mold_flared", "mold_beehive", "mold_pagoda"));
        PAGES.put("echo_chamber", List.of("echo_keystone", "echo_vault_brick"));
        PAGES.put("censer_bell", List.of("censer_bell"));
        PAGES.put("wool_muffler", List.of("wool_muffler"));
        PAGES.put("hollow_cast_bell", List.of("hollow_cast_bell"));
    }

    private WeekInfo() {
    }
}
