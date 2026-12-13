package net.ekotsk.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ekotsk.block.ModBlocks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;

public class QohorySmelteryRecipe extends AbstractCookingRecipe {
    public QohorySmelteryRecipe(String group, CookingBookCategory category, Ingredient ingredient,
                                ItemStack result, float experience, int cookingTime) {
        super(ModRecipes.QOHORY_SMELTERY_RECIPE.get(), group, category, ingredient, result, experience, cookingTime);
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(ModBlocks.QOHORY_SMELTERY.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.QOHORY_SMELTERY_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.QOHORY_SMELTERY_RECIPE.get();
    }

    public static class Type implements RecipeType<QohorySmelteryRecipe> {
        public static final String ID = "qohory_smeltery";
    }
    public static class Serializer implements RecipeSerializer<QohorySmelteryRecipe> {
        private final int defaultCookingTime;
        public Serializer(int defaultCookingTime) { this.defaultCookingTime = defaultCookingTime; }

        @Override
        public MapCodec<QohorySmelteryRecipe> codec() {
            return RecordCodecBuilder.mapCodec(i -> i.group(
                    Codec.STRING.optionalFieldOf("group", "").forGetter(r -> r.getGroup()),
                    CookingBookCategory.CODEC.optionalFieldOf("category", CookingBookCategory.MISC).forGetter(r -> r.category()),
                    Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(r -> r.ingredient),
                    ItemStack.CODEC.fieldOf("result").forGetter(r -> r.result),
                    Codec.FLOAT.optionalFieldOf("experience", 0.0F).forGetter(r -> r.experience),
                    Codec.INT.optionalFieldOf("cookingtime", defaultCookingTime).forGetter(r -> r.cookingTime)
            ).apply(i, QohorySmelteryRecipe::new));
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, QohorySmelteryRecipe> streamCodec() {
            return StreamCodec.of(
                    (buf, r) -> {
                        buf.writeUtf(r.getGroup());
                        buf.writeEnum(r.category());
                        Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.ingredient);
                        ItemStack.STREAM_CODEC.encode(buf, r.result);
                        buf.writeFloat(r.experience);
                        buf.writeVarInt(r.cookingTime);
                    },
                    buf -> new QohorySmelteryRecipe(
                            buf.readUtf(),
                            buf.readEnum(CookingBookCategory.class),
                            Ingredient.CONTENTS_STREAM_CODEC.decode(buf),
                            ItemStack.STREAM_CODEC.decode(buf),
                            buf.readFloat(),
                            buf.readVarInt())
            );
        }
    }
}
