package com.glitchcat.poisondragons.gametest;

import com.github.alexthe666.iceandfire.client.gui.bestiary.GuiBestiary;
import com.github.alexthe666.iceandfire.enums.EnumBestiaryPages;
import com.github.alexthe666.iceandfire.item.IafItemRegistry;
import com.glitchcat.poisondragons.registry.PDBestiary;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** Vitrine: o bestiário aberto numa página do mod, ou no índice. */
final class BookPages extends GuiBestiary {
    private BookPages(ItemStack book) {
        super(book);
    }

    static void open(PDBestiary chapter, int spread, String language) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.languageCode = language;
        if (mc.options.guiScale().get() != 2) {
            mc.options.guiScale().set(2);
            mc.resizeDisplay();
        }
        ItemStack book = new ItemStack(IafItemRegistry.BESTIARY.get());
        book.getOrCreateTag().putIntArray("Pages", EnumBestiaryPages.ALL_INDEXES);
        BookPages screen = new BookPages(book);
        if (chapter == null) {
            screen.indexPages = spread;
        } else {
            screen.index = false;
            screen.pageType = EnumBestiaryPages.valueOf(chapter.page());
            screen.bookPages = spread;
        }
        mc.setScreen(screen);
    }

    static void close() {
        Minecraft mc = Minecraft.getInstance();
        mc.options.languageCode = "en_us";
        mc.options.guiScale().set(0);
        mc.resizeDisplay();
        mc.setScreen(null);
    }
}
