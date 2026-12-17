package me.pinnacle.fragstealers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AtomicYamlUpgradeBehaviorTest {
    @TempDir
    Path directory;

    @Test
    void failedItemSerializationLeavesExistingFileAndAllowsLaterSave() throws Exception {
        JavaPlugin plugin = mock(JavaPlugin.class);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("AtomicYamlUpgradeBehaviorTest"));
        Path target = directory.resolve("mailboxes.yml");
        String original = "mailboxes: {}\n";
        Files.writeString(target, original);

        YamlConfiguration failing = mock(YamlConfiguration.class);
        doAnswer(invocation -> {
            File temporary = invocation.getArgument(0);
            Files.writeString(temporary.toPath(), "incomplete data\n");
            throw new IllegalStateException("Simulated item codec serialization failure");
        }).when(failing).save(any(File.class));

        assertFalse(AtomicYaml.save(plugin, failing, target.toFile()));
        assertEquals(original, Files.readString(target));
        assertFalse(Files.exists(directory.resolve("mailboxes.yml.tmp")));

        YamlConfiguration recovered = new YamlConfiguration();
        recovered.set("mailboxes.recovered.owner-name", "Owner");
        assertTrue(AtomicYaml.save(plugin, recovered, target.toFile()));
        assertEquals("Owner", YamlConfiguration.loadConfiguration(target.toFile())
            .getString("mailboxes.recovered.owner-name"));
        assertFalse(Files.exists(directory.resolve("mailboxes.yml.tmp")));
    }
}
