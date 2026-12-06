package net.ekotsk.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public class QohoryAnvilRecipe implements Recipe<Container> {
    public static final int MAX_SLOTS = 6;

    private final ResourceLocation id;
    private final ItemStack result;
    private final NonNullList<Ingredient> ingredients; // один ингредиент = один слот

    public QohoryAnvilRecipe(ResourceLocation id, ItemStack result, NonNullList<Ingredient> ingredients) {
        if (ingredients.isEmpty()) {
            throw new IllegalArgumentException("Anvil recipe must have at least one ingredient");
        }
        if (ingredients.size() > MAX_SLOTS) {
            throw new IllegalArgumentException("Anvil recipe supports at most " + MAX_SLOTS + " ingredients");
        }
        this.id = id;
        this.result = result;
        this.ingredients = ingredients;
    }

    @Override
    public boolean matches(Container container, Level level) {
        int containerSize = container.getContainerSize();
        // рецепт не влезет в контейнер — не совпадение
        if (ingredients.size() > containerSize) return false;

        for (int i = 0; i < containerSize; i++) {
            ItemStack stack = container.getItem(i);
            if (i < ingredients.size()) {
                // слот i должен содержать именно i-й ингредиент рецепта
                if (!ingredients.get(i).test(stack)) return false;
            } else {
                // лишние слоты (сверх заданных рецептом) должны быть пустыми
                if (!stack.isEmpty()) return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(Container container, RegistryAccess registryAccess) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registryAccess) {
        return result.copy();
    }

    @Override
    public ItemStack getToastSymbol() {
        return result.copy();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return ingredients;
    }

    @Override
    public ResourceLocation getId() { return id; }

    @Override
    public RecipeSerializer<?> getSerializer() { return ModRecipes.QOHORY_ANVIL_SERIALIZER.get(); }

    @Override
    public RecipeType<?> getType() { return ModRecipes.QOHORY_ANVIL_RECIPE.get(); }

    /** Ингредиент для конкретного слота (Ingredient.EMPTY, если слот не задан). */
    public Ingredient getIngredient(int slot) {
        return slot >= 0 && slot < ingredients.size() ? ingredients.get(slot) : Ingredient.EMPTY;
    }

    public ItemStack getResult() { return result.copy(); }

    public static class Type implements RecipeType<QohoryAnvilRecipe> {
        public static final String ID = "qohory_anvil";
    }

    public static class Serializer implements RecipeSerializer<QohoryAnvilRecipe> {

        @Override
        public QohoryAnvilRecipe fromJson(ResourceLocation id, JsonObject json) {
            if (!json.has("ingredients")) {
                throw new JsonSyntaxException("Missing 'ingredients', expected an array of ingredients (max " + MAX_SLOTS + ")");
            }
            JsonArray array = GsonHelper.getAsJsonArray(json, "ingredients");
            if (array.size() == 0) {
                throw new JsonSyntaxException("'ingredients' must not be empty");
            }
            if (array.size() > MAX_SLOTS) {
                throw new JsonSyntaxException("'ingredients' must contain at most " + MAX_SLOTS + " entries (got " + array.size() + ")");
            }
            NonNullList<Ingredient> ingredients = NonNullList.create();
            for (JsonElement el : array) {
                ingredients.add(Ingredient.fromJson(el));
            }

            if (!json.has("result")) {
                throw new JsonSyntaxException("Missing 'result', expected to find an object");
            }
            ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));

            return new QohoryAnvilRecipe(id, result, ingredients);
        }

        @Override
        public QohoryAnvilRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            int size = buf.readVarInt();
            if (size <= 0 || size > MAX_SLOTS) {
                throw new IllegalArgumentException("Invalid anvil ingredient count from network: " + size);
            }
            NonNullList<Ingredient> ingredients = NonNullList.create();
            for (int i = 0; i < size; i++) {
                ingredients.add(Ingredient.fromNetwork(buf));
            }
            ItemStack result = buf.readItem();
            return new QohoryAnvilRecipe(id, result, ingredients);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, QohoryAnvilRecipe recipe) {
            buf.writeVarInt(recipe.ingredients.size());
            for (Ingredient ingredient : recipe.ingredients) {
                ingredient.toNetwork(buf);
            }
            buf.writeItem(recipe.result);
        }
    }
}