package net.ekotsk.recipe;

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
    private final ResourceLocation id;
    private final ItemStack result;
    private final Ingredient material;
    private final int materialCount;

    public QohoryAnvilRecipe(ResourceLocation id, ItemStack result, Ingredient material, int materialCount) {
        this.id = id;
        this.result = result;
        this.material = material;
        // [ИЗМЕНЕНИЕ #4b] защита от 0 и отрицательных значений в JSON
        this.materialCount = Math.max(1, materialCount);
    }

    @Override
    public boolean matches(Container container, Level level) {
        int count = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (material.test(stack)) {
                count += stack.getCount();
            }
        }
        return count >= materialCount;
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

    // [ИЗМЕНЕНИЕ #1] в 1.20.1 метод абстрактный в Recipe — без него класс не компилируется
    @Override
    public ItemStack getToastSymbol() {
        return result.copy(); // либо new ItemStack(ModBlocks.QOHORY_ANVIL.get())
    }

    // [ИЗМЕНЕНИЕ #2] дефолт возвращает пустой список; нужно для JEI/REI и для Screen
    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(material);
        return list;
    }

    @Override
    public ResourceLocation getId() { return id; }

    @Override
    public RecipeSerializer<?> getSerializer() { return ModRecipes.QOHORY_ANVIL_SERIALIZER.get(); }

    @Override
    public RecipeType<?> getType() { return ModRecipes.QOHORY_ANVIL_RECIPE.get(); }

    public Ingredient getMaterial() { return material; }
    public int getMaterialCount() { return materialCount; }
    public ItemStack getResult() { return result.copy(); }

    public static class Type implements RecipeType<QohoryAnvilRecipe> {
        public static final String ID = "qohory_anvil";
        // [ИЗМЕНЕНИЕ #6] INSTANCE удалён: регистрация идёт через Type::new
    }

    public static class Serializer implements RecipeSerializer<QohoryAnvilRecipe> {

        @Override
        public QohoryAnvilRecipe fromJson(ResourceLocation id, JsonObject json) {
            // [ИЗМЕНЕНИЕ #5] внятная ошибка вместо NPE
            if (!json.has("ingredient")) {
                throw new JsonSyntaxException("Missing ingredient, expected to find a string, object or array");
            }
            Ingredient ingredient = Ingredient.fromJson(json.get("ingredient"));
            // [ИЗМЕНЕНИЕ #4] material_count теперь опционален (дефолт 1)
            int materialCount = GsonHelper.getAsInt(json, "material_count", 1);
            if (!json.has("result")) {
                throw new JsonSyntaxException("Missing result, expected to find an object");
            }
            ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            return new QohoryAnvilRecipe(id, result, ingredient, materialCount);
        }

        @Override
        public QohoryAnvilRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            // [ИЗМЕНЕНИЕ #3] group убран: у рецепта его нет, getGroup() всегда ""
            Ingredient ingredient = Ingredient.fromNetwork(buf);
            ItemStack result = buf.readItem();
            int materialCount = buf.readVarInt();
            return new QohoryAnvilRecipe(id, result, ingredient, materialCount);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, QohoryAnvilRecipe recipe) {
            recipe.material.toNetwork(buf);
            buf.writeItem(recipe.result);
            buf.writeVarInt(recipe.materialCount);
        }
    }
}