package net.ekotsk.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

import java.util.List;

public class QohoryAnvilRecipe implements Recipe<RecipeInput> {
    public static final int MAX_SLOTS = 6;
    private final ItemStack result;
    private final NonNullList<Ingredient> ingredients;

    public QohoryAnvilRecipe(ItemStack result, NonNullList<Ingredient> ingredients) {
        if (ingredients.isEmpty())
            throw new IllegalArgumentException("Anvil recipe must have at least one ingredient");
        if (ingredients.size() > MAX_SLOTS)
            throw new IllegalArgumentException("Anvil recipe supports at most " + MAX_SLOTS + " ingredients");
        this.result = result;
        this.ingredients = ingredients;
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        int size = input.size();
        if (ingredients.size() > size) return false;
        for (int i = 0; i < size; i++) {
            ItemStack stack = input.getItem(i);
            if (i < ingredients.size()) {
                if (!ingredients.get(i).test(stack)) return false;
            } else if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override public boolean canCraftInDimensions(int width, int height) { return true; }

    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return result.copy(); }

    @Override public ItemStack getToastSymbol() { return result.copy(); }

    @Override public NonNullList<Ingredient> getIngredients() { return ingredients; }

    @Override public RecipeSerializer<?> getSerializer() { return ModRecipes.QOHORY_ANVIL_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipes.QOHORY_ANVIL_RECIPE.get(); }

    public Ingredient getIngredient(int slot) {
        return slot >= 0 && slot < ingredients.size() ? ingredients.get(slot) : Ingredient.EMPTY;
    }

    public ItemStack getResult() { return result.copy(); }

    private static final Codec<NonNullList<Ingredient>> INGREDIENTS_CODEC =
            Ingredient.CODEC_NONEMPTY.listOf().flatXmap(
                    list -> {
                        if (list.isEmpty() || list.size() > MAX_SLOTS)
                            return DataResult.error(() -> "Anvil recipe needs 1.." + MAX_SLOTS + " ingredients, got " + list.size());
                        NonNullList<Ingredient> n = NonNullList.create();
                        n.addAll(list);
                        return DataResult.success(n);
                    },
                    n -> DataResult.success(List.copyOf(n))
            );

    public static final MapCodec<QohoryAnvilRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ItemStack.CODEC.fieldOf("result").forGetter(r -> r.result),
            INGREDIENTS_CODEC.fieldOf("ingredients").forGetter(r -> r.ingredients)
    ).apply(instance, QohoryAnvilRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, QohoryAnvilRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, recipe) -> {
                buf.writeVarInt(recipe.ingredients.size());
                for (Ingredient ing : recipe.ingredients) Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ing);
                ItemStack.STREAM_CODEC.encode(buf, recipe.result);
            },
            buf -> {
                int size = buf.readVarInt();
                if (size <= 0 || size > MAX_SLOTS)
                    throw new IllegalArgumentException("Invalid anvil ingredient count from network: " + size);
                NonNullList<Ingredient> ingredients = NonNullList.create();
                for (int i = 0; i < size; i++) ingredients.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buf));
                ItemStack result = ItemStack.STREAM_CODEC.decode(buf);
                return new QohoryAnvilRecipe(result, ingredients);
            }
    );

    public static class Type implements RecipeType<QohoryAnvilRecipe> {
        public static final String ID = "qohory_anvil";
    }

    public static class Serializer implements RecipeSerializer<QohoryAnvilRecipe> {
        @Override public MapCodec<QohoryAnvilRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, QohoryAnvilRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
