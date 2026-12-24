package com.glitchcat.poisondragons.gametest;

import com.github.alexthe666.iceandfire.enums.EnumBestiaryPages;
import com.github.alexthe666.iceandfire.item.IafItemRegistry;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.registry.PDBestiary;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Locale;

/** Os capítulos do mod no bestiário do Ice and Fire. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class BestiaryGameTests {
    /** Quantos capítulos o Ice and Fire tem: os nossos vêm depois, porque o livro guarda números de ordem. */
    private static final int THEIRS = 27;

    /** Os capítulos entram no fim da lista, na ordem, e cada página dupla tem texto nos dois idiomas. */
    @GameTest(template = "arena")
    public static void bestiaryHasOurChapters(GameTestHelper h) {
        EnumBestiaryPages[] all = EnumBestiaryPages.values();
        h.assertTrue(all.length == THEIRS + PDBestiary.values().length, "capítulos no livro: " + all.length);
        h.assertTrue(EnumBestiaryPages.ALL_PAGES.size() == all.length, "páginas sorteáveis: " + EnumBestiaryPages.ALL_PAGES.size());
        for (PDBestiary chapter : PDBestiary.values()) {
            EnumBestiaryPages page = EnumBestiaryPages.valueOf(chapter.page());
            h.assertTrue(page.ordinal() == THEIRS + chapter.ordinal() && page.pages == chapter.lastPage, chapter + " fora do lugar");
            for (String language : new String[]{"en_us", "pt_br"}) {
                for (int i = 0; i <= chapter.lastPage; i++) {
                    String file = "/assets/iceandfire/lang/bestiary/" + language + "_0/" + chapter.page().toLowerCase(Locale.ROOT) + "_" + i + ".txt";
                    h.assertTrue(BestiaryGameTests.class.getResource(file) != null, "falta " + file);
                }
            }
        }
        h.succeed();
    }

    /** O caminho do atril: um capítulo do mod se escreve num livro comum, uma vez só. */
    @GameTest(template = "arena")
    public static void bestiaryLearnsOurChapters(GameTestHelper h) {
        ItemStack book = new ItemStack(IafItemRegistry.BESTIARY.get());
        book.getOrCreateTag().putIntArray("Pages", new int[]{0});
        EnumBestiaryPages page = EnumBestiaryPages.valueOf(PDBestiary.GENETICS.page());
        h.assertTrue(EnumBestiaryPages.possiblePages(book).contains(page), "o atril deveria oferecer a página");
        h.assertTrue(EnumBestiaryPages.addPage(page, book), "a página deveria entrar no livro");
        h.assertTrue(!EnumBestiaryPages.addPage(page, book), "a mesma página entrou duas vezes");
        h.assertTrue(!EnumBestiaryPages.possiblePages(book).contains(page), "o atril não deveria oferecer o que já está escrito");
        h.succeed();
    }
}
