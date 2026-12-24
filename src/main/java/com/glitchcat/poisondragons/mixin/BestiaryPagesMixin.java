package com.glitchcat.poisondragons.mixin;

import com.github.alexthe666.iceandfire.enums.EnumBestiaryPages;
import com.glitchcat.poisondragons.registry.PDBestiary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;

/**
 * Os capítulos do mod entram no fim da lista do bestiário no momento em que ela é montada. Assim o livro, o atril, os
 * manuscritos e a dica do item tratam esses capítulos como os do próprio Ice and Fire.
 */
@Mixin(value = EnumBestiaryPages.class, remap = false)
public abstract class BestiaryPagesMixin {

    @Invoker("<init>")
    private static EnumBestiaryPages poisondragons$create(String name, int ordinal, int pages) {
        throw new AssertionError();
    }

    @Inject(method = "$values", at = @At("RETURN"), cancellable = true)
    private static void poisondragons$addChapters(CallbackInfoReturnable<EnumBestiaryPages[]> cir) {
        EnumBestiaryPages[] theirs = cir.getReturnValue();
        PDBestiary[] ours = PDBestiary.values();
        EnumBestiaryPages[] all = Arrays.copyOf(theirs, theirs.length + ours.length);
        for (int i = 0; i < ours.length; i++) {
            all[theirs.length + i] = poisondragons$create(ours[i].page(), theirs.length + i, ours[i].lastPage);
        }
        cir.setReturnValue(all);
    }
}
