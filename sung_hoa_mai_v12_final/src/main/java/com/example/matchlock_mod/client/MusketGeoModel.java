package com.example.matchlock_mod.client;

import com.example.matchlock_mod.MatchlockMod;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class MusketGeoModel extends GeoModel<MatchlockMod.MatchlockMusketItem> {
    private static final Identifier MODEL =
        new Identifier(MatchlockMod.MOD_ID, "geo/sung_hoa_mai.geo.json");
    private static final Identifier TEXTURE =
        new Identifier(MatchlockMod.MOD_ID, "textures/item/matchlock_musket.png");
    private static final Identifier ANIMATIONS =
        new Identifier(MatchlockMod.MOD_ID, "animations/sung_hoa_mai.animation.json");

    @Override
    public Identifier getModelResource(MatchlockMod.MatchlockMusketItem animatable) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(MatchlockMod.MatchlockMusketItem animatable) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(MatchlockMod.MatchlockMusketItem animatable) {
        return ANIMATIONS;
    }
}
