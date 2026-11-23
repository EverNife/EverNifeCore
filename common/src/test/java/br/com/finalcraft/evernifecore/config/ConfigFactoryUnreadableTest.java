package br.com.finalcraft.evernifecore.config;

import br.com.finalcraft.evernifecore.ecplugin.ECPluginData;
import br.com.finalcraft.evernifecore.testing.Logs;
import br.com.finalcraft.evernifecore.testing.Plugins;
import br.com.finalcraft.evernifecore.testing.junit.ECoreTest;
import br.com.finalcraft.everyconfig.config.Config;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A plugin's file that cannot be parsed opens empty and stays on disk as it was, with a copy in {@code .bak} unless a
 * newer {@code .bak} is already there; the plugin's log has to say which, and nothing the disk contradicts.
 */
@ECoreTest
class ConfigFactoryUnreadableTest {

    private static final String PLUGIN = "UnreadableConfigPlugin";
    private static final String WARNING = "could not be read (broken YAML)";
    private static final String BROKEN = "settings: [unclosed\n  - : :\n";

    @TempDir
    Path tempDir;

    @AfterEach
    void teardown() {
        Plugins.forget(PLUGIN);
    }

    private Path folder() throws Exception {
        return Files.createDirectories(tempDir.resolve(PLUGIN));
    }

    private ECPluginData pluginWith(String yaml) throws Exception {
        Files.write(folder().resolve("config.yml"), yaml.getBytes(StandardCharsets.UTF_8));
        return Plugins.fakePluginData(PLUGIN, folder().toFile());
    }

    private String read(String fileName) throws Exception {
        return new String(Files.readAllBytes(folder().resolve(fileName)), StandardCharsets.UTF_8);
    }

    @Test
    void aBrokenFileStaysInPlaceWithACopyAndTheWarningSaysSo() throws Exception {
        ECPluginData plugin = pluginWith(BROKEN);

        List<String> logged = Logs.capture(() -> ConfigFactory.open(plugin, "config.yml"));

        assertEquals(BROKEN, read("config.yml"), "the open leaves the broken file where it was");
        assertEquals(BROKEN, read("config.yml.bak"), "the .bak is a copy of it");
        assertTrue(logged.stream().anyMatch(line -> line.contains(WARNING)
                && line.contains("config.yml is left as it was until it is saved")
                && line.contains("A copy of the broken file is in config.yml.bak")), logged.toString());
    }

    @Test
    void aSaveWritesTheDefaultsOverTheBrokenFileAndTheCopyStays() throws Exception {
        ECPluginData plugin = pluginWith(BROKEN);
        Config config = ConfigFactory.open(plugin, "config.yml");

        config.getOrSetValueIfAbsent("settings.enabled", true);
        config.saveIfNewSeededDefaults();

        assertTrue(read("config.yml").contains("enabled: true"), read("config.yml"));
        assertEquals(BROKEN, read("config.yml.bak"), "the copy is the only place the broken text is left");
    }

    @Test
    void aNewerBakIsKeptAndTheWarningSaysItIsNoCopy() throws Exception {
        ECPluginData plugin = pluginWith(BROKEN);
        String rescue = "settings:\n  enabled: false\n";
        Path bak = Files.write(folder().resolve("config.yml.bak"), rescue.getBytes(StandardCharsets.UTF_8));
        Files.setLastModifiedTime(bak, FileTime.fromMillis(System.currentTimeMillis() + 60_000));

        List<String> logged = Logs.capture(() -> ConfigFactory.open(plugin, "config.yml"));

        assertEquals(rescue, read("config.yml.bak"), "the newer .bak is kept");
        assertEquals(BROKEN, read("config.yml"));
        assertTrue(logged.stream().anyMatch(line -> line.contains(WARNING) && line.contains("is NOT a copy of this broken file")),
                logged.toString());
        assertFalse(logged.stream().anyMatch(line -> line.contains("A copy of the broken file is in")), logged.toString());
    }

    @Test
    void aGoodFileWarnsNothing() throws Exception {
        ECPluginData plugin = pluginWith("settings:\n  enabled: true\n");

        List<String> logged = Logs.capture(() -> ConfigFactory.open(plugin, "config.yml"));

        assertFalse(logged.stream().anyMatch(line -> line.contains(WARNING)), logged.toString());
    }
}
