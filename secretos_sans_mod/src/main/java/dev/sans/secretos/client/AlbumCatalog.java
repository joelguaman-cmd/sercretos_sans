package dev.sans.secretos.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sans.secretos.SecretosSans;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Catalogo de categorias y personajes: assets/secretos_sans/secretos.json */
public final class AlbumCatalog {
    public record Category(String id, String name, String icon, int color) {}

    public record Entry(String id, String name, String cat, String dato) {}

    private final List<Category> categories = new ArrayList<>();
    private final List<Entry> entries = new ArrayList<>();
    private final Map<String, Entry> byId = new HashMap<>();

    public List<Category> categories() {
        return categories;
    }

    public List<Entry> entries() {
        return entries;
    }

    public Entry entry(String id) {
        return byId.get(id);
    }

    public List<Entry> byCat(String catId) {
        List<Entry> res = new ArrayList<>();
        for (Entry e : entries) {
            if (e.cat().equals(catId)) {
                res.add(e);
            }
        }
        return res;
    }

    public ItemStack icon(Category c) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(c.icon()));
        return new ItemStack(item);
    }

    public static AlbumCatalog load() {
        AlbumCatalog catalog = new AlbumCatalog();
        ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(SecretosSans.MOD_ID, "secretos.json");
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                Minecraft.getInstance().getResourceManager().open(rl), StandardCharsets.UTF_8))) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray cats = root.getAsJsonArray("categories");
            for (JsonElement el : cats) {
                JsonObject o = el.getAsJsonObject();
                int color = 0xFF000000 | Integer.parseInt(o.get("color").getAsString(), 16);
                catalog.categories.add(new Category(
                        o.get("id").getAsString(), o.get("name").getAsString(), o.get("icon").getAsString(), color));
            }
            JsonArray chars = root.getAsJsonArray("characters");
            for (JsonElement el : chars) {
                JsonObject o = el.getAsJsonObject();
                Entry e = new Entry(o.get("id").getAsString(), o.get("name").getAsString(),
                        o.get("cat").getAsString(), o.get("dato").getAsString());
                catalog.entries.add(e);
                catalog.byId.put(e.id(), e);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        // orden alfabetico (sin distinguir mayusculas ni tildes)
        Collator col = Collator.getInstance(Locale.forLanguageTag("es"));
        col.setStrength(Collator.PRIMARY);
        catalog.categories.sort((a, b) -> col.compare(a.name(), b.name()));
        catalog.entries.sort((a, b) -> col.compare(a.name(), b.name()));
        return catalog;
    }
}
