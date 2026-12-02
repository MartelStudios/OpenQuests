import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.AssetStore;
import com.hypixel.hytale.builtin.tagset.TagSetPlugin;
import com.hypixel.hytale.builtin.tagset.config.NPCGroup;
import com.hypixel.hytale.server.core.event.events.BootEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.npc.NPCPlugin;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class AuthorPackProbe extends JavaPlugin {
    public AuthorPackProbe(JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        getEventRegistry().register(BootEvent.class, event -> checkAssets());
    }

    private void checkAssets() {
        try {
            String pack = Files.readString(Path.of("pack-id.txt")).strip();
            int assets = 0;
            int memberships = 0;
            boolean passed = true;
            for (String line : Files.readAllLines(Path.of("expected-assets.tsv"))) {
                String[] entry = line.split("\t");
                String folder = entry[0];
                String id = entry[1];
                if (entry.length == 3) {
                    String role = entry[2];
                    int groupIndex = NPCGroup.getAssetMap().getIndexOrDefault(id, -1);
                    NPCPlugin npc = NPCPlugin.get();
                    if (groupIndex < 0 || !npc.hasRoleName(role) ||
                        !TagSetPlugin.get(NPCGroup.class).tagInSet(groupIndex, npc.getIndex(role))) {
                        System.out.println("AUTHOR PACK PROBE ERROR missing membership " + id + ": " + role);
                        passed = false;
                    }
                    memberships++;
                } else {
                    boolean loaded = AssetRegistry.getStoreMap().values().stream()
                        .filter(store -> store.getPath().replace('\\', '/').replaceAll("/$", "").equals(folder))
                        .anyMatch(store -> loadedFrom(store, id, pack));
                    if (!loaded) {
                        System.out.println("AUTHOR PACK PROBE ERROR missing asset " + folder + "/" + id + " from " + pack);
                        passed = false;
                    }
                    assets++;
                }
            }
            if (passed) {
                System.out.println("AUTHOR PACK PROBE PASSED " + pack + ": " + assets +
                    " assets, " + memberships + " NPC group memberships");
            }
        } catch (IOException error) {
            throw new IllegalStateException("Cannot read expected author pack assets", error);
        }
    }

    @SuppressWarnings("unchecked")
    private static boolean loadedFrom(AssetStore<?, ?, ?> store, String id, String pack) {
        var map = (com.hypixel.hytale.assetstore.AssetMap<String, ?>) store.getAssetMap();
        return map.getAsset(id) != null && pack.equals(map.getAssetPack(id));
    }
}
