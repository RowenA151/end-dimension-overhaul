package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModItems;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The End's music disc, "Lattice": a jukebox song of its own, found in the Keeper dungeon and Eyrie vaults. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class MusicDiscGameTests {
    @GameTest(template = "empty5", batch = "music_disc")
    public static void theLatticeDiscPlaysItsSongAndLiesInTheVaults(GameTestHelper h) {
        ItemStack disc = new ItemStack(ModItems.MUSIC_DISC_LATTICE.get());
        var playable = disc.get(DataComponents.JUKEBOX_PLAYABLE);
        h.assertTrue(playable != null, "the disc has no jukebox_playable component");
        h.assertTrue(playable.song().key() == ModItems.LATTICE_SONG, "the disc plays " + playable.song().key());
        var songs = h.getLevel().registryAccess().registryOrThrow(Registries.JUKEBOX_SONG);
        JukeboxSong song = songs.get(ModItems.LATTICE_SONG);
        h.assertTrue(song != null, "no jukebox song endoverhaul:lattice");
        h.assertTrue(song.comparatorOutput() == 12 && song.lengthInSeconds() > 120 && song.lengthInSeconds() < 200,
                "the song is " + song.lengthInSeconds() + " s, comparator " + song.comparatorOutput());
        h.assertTrue(song.soundEvent().value().getLocation().equals(EndOverhaul.id("music_disc.lattice")), "the song's sound is " + song.soundEvent());
        h.assertTrue(disc.getRarity() == net.minecraft.world.item.Rarity.RARE && disc.getMaxStackSize() == 1, "the disc is not a rare single");
        h.assertTrue(disc.is(net.minecraft.tags.ItemTags.create(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "music_discs"))),
                "the disc is not in #c:music_discs");

        // The Eyrie Vault: fixed seeds, so the same rolls every run.
        var eyrie = h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("vault/eyrie")));
        int found = 0;
        for (long seed = 0; seed < 300; seed++) {
            LootParams params = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)))
                    .create(LootContextParamSets.VAULT);
            for (ItemStack s : eyrie.getRandomItems(params, seed)) if (s.is(ModItems.MUSIC_DISC_LATTICE.get())) found++;
        }
        h.assertTrue(found > 5 && found < 120, "300 Eyrie Vault rolls gave " + found + " Lattice discs (a modest chance expected)");

        // The Keeper dungeon's vault (its rolls draw a chart, so read the table instead of rolling it).
        try (InputStream in = EndOverhaul.class.getResourceAsStream("/data/endoverhaul/loot_table/vault/keeper_dungeon.json")) {
            h.assertTrue(in != null && new String(in.readAllBytes(), StandardCharsets.UTF_8).contains("\"endoverhaul:music_disc_lattice\""),
                    "the Keeper dungeon vault has no Lattice disc");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        h.succeed();
    }
}
