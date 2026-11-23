package br.com.finalcraft.evernifecore.logic.reward;

import br.com.finalcraft.evernifecore.ecplugin.ECPluginData;
import br.com.finalcraft.evernifecore.logic.Effect;
import br.com.finalcraft.evernifecore.logic.Effects;
import br.com.finalcraft.evernifecore.testing.ECoreTestWorld;
import br.com.finalcraft.evernifecore.testing.LogicWorld;
import br.com.finalcraft.evernifecore.testing.Logs;
import br.com.finalcraft.evernifecore.testing.Platforms;
import br.com.finalcraft.evernifecore.testing.Plugins;
import br.com.finalcraft.evernifecore.time.ECScheduler;
import br.com.finalcraft.evernifecore.types.ParamSpec;
import br.com.finalcraft.evernifecore.types.TypeDescriptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import static br.com.finalcraft.evernifecore.logic.reward.RewardFixtures.node;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A reward effect whose type nobody registered stays pending (a plugin may still register it), and the plugin that read
 * the table hears about it once every plugin has enabled - unless the type arrived by then.
 */
class RewardUnregisteredTypeTest {

    private static final String UNREGISTERED = "has an effect of type";

    @TempDir
    Path tempDir;

    private ECoreTestWorld world;
    private LogicWorld raid;
    private ECScheduler.MainThread inline;
    /** What was asked to run "once every plugin has enabled" - the test decides when that moment comes. */
    private final List<Runnable> afterEnable = new ArrayList<>();
    private RewardOccasion occasion;

    @BeforeEach
    void open() {
        world = Platforms.lenient().mainThreadInline().install();
        raid = LogicWorld.open("FakeRaid", tempDir.resolve("raid"));
        occasion = RewardOccasion.builder(raid.getOwner(), "stage-won").build();
        inline = ECScheduler.getMainThread();
        ECScheduler.setMainThread(new ECScheduler.MainThread() {
            @Override
            public boolean isServerThread() {
                return inline.isServerThread();
            }

            @Override
            public <T> CompletableFuture<T> onMainThread(Supplier<T> task) {
                return inline.onMainThread(task);
            }

            @Override
            public <T> CompletableFuture<T> onMainThreadLater(Supplier<T> task) {
                CompletableFuture<T> done = new CompletableFuture<>();
                afterEnable.add(() -> done.complete(task.get()));
                return done;
            }
        });
    }

    @AfterEach
    void close() {
        ECScheduler.setMainThread(inline);
        Effects.registry().unregisterAll(raid.getOwner());
        raid.close();
        world.close();
    }

    private List<String> everyPluginEnabled() {
        List<Runnable> due = new ArrayList<>(afterEnable);
        afterEnable.clear();
        return Logs.capture(() -> due.forEach(Runnable::run));
    }

    @Test
    void aTypeNobodyRegistersWarnsOnceEveryPluginEnabled() {
        List<String> whileReading = new ArrayList<>();
        RewardTable[] table = new RewardTable[1];
        whileReading.addAll(Logs.capture(() -> table[0] = RewardTable.parse(raid.getOwner(), occasion,
                node("[{'name': 'winners', 'effects': [{'type': 'mony', 'amount': 5}]}]"))));

        assertEquals("mony", Effects.getPendingType(table[0].getSteps().get(0).getEffects().getEffects().get(0)), "read, and kept pending");
        assertFalse(whileReading.stream().anyMatch(line -> line.contains(UNREGISTERED)), "a plugin may still register it: " + whileReading);
        assertEquals(1, afterEnable.size(), "one warning for the one pending effect");

        List<String> logged = everyPluginEnabled();

        String step = RewardRule.labelOf(0, "winners");
        assertTrue(logged.stream().anyMatch(line -> line.contains(step) && line.contains("'mony'") && line.contains("Fix the type name")
                && line.contains("load the plugin that registers 'mony'")), logged.toString());
    }

    @Test
    void aTypeAnotherPluginRegistersBeforeEveryPluginEnabledResolvesSilently() {
        RewardTable table = RewardTable.parse(raid.getOwner(), occasion,
                node("[{'effects': [{'type': 'guild-title', 'title': 'Raider'}]}]"));
        Effect effect = table.getSteps().get(0).getEffects().getEffects().get(0);
        assertEquals("guild-title", Effects.getPendingType(effect));

        ECPluginData guild = Plugins.fakePluginData("FakeGuild", tempDir.resolve("guild").toFile());
        try {
            Effects.registry().register(guild, TypeDescriptor.<Effect>of("fakeguild:guild-title")
                    .describe("Grants a guild title.")
                    .param(ParamSpec.required("title", ParamSpec.Kind.STRING, "The title."))
                    .factory(params -> ctx -> { })
                    .build());

            List<String> logged = everyPluginEnabled();

            assertNull(Effects.getPendingType(effect), "the late registration resolved it");
            assertFalse(logged.stream().anyMatch(line -> line.contains(UNREGISTERED)), logged.toString());
        } finally {
            Effects.registry().unregisterAll(guild);
            Plugins.forget("FakeGuild");
        }
    }
}
