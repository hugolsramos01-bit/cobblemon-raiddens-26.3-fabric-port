package com.necro.raid.dens.common.compat.megashowdown;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.properties.AspectPropertyType;
import com.cobblemon.mod.common.pokemon.properties.StringProperty;
import com.necro.raid.dens.common.data.raid.RaidType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Optional Mega Showdown integration kept reflection-only to avoid binding its
 * Minecraft-mapped signatures at compile time. */
public abstract class RaidDensMSDCompat {
    private static final String ITEMS = "com.github.yajatkaul.mega_showdown.item.MegaShowdownItems";
    private static final String BLOCKS = "com.github.yajatkaul.mega_showdown.block.MegaShowdownBlocks";
    private static final String EFFECT = "com.github.yajatkaul.mega_showdown.api.codec.Effect";

    public static void setupTera(Pokemon pokemon) {
        StringProperty property = AspectPropertyType.INSTANCE.fromString("msd:tera_" + pokemon.getTeraType().showdownId());
        if (property.matches(pokemon)) return;
        property.apply(pokemon);
        applyEffects(pokemon, "mega_showdown:tera_init_" + pokemon.getTeraType().showdownId().toLowerCase(Locale.ROOT), false);
        pokemon.getPersistentData().putBoolean("is_tera", true);
    }

    public static void setupDmax(PokemonEntity pokemonEntity, Pokemon pokemon) {
        StringProperty property = AspectPropertyType.INSTANCE.fromString("msd:dmax");
        if (property.matches(pokemon)) return;
        property.apply(pokemon);
        applyEffects(pokemon, "mega_showdown:dynamax", pokemon.getGmaxFactor());
        pokemon.getPersistentData().putBoolean("is_max", true);
        try {
            invokeStatic("com.github.yajatkaul.mega_showdown.utils.GlowHandler", "applyDynamaxGlow", pokemonEntity);
        } catch (NullPointerException ignored) {
            // Mega Showdown only attaches this client visual when a render entity is available.
        }
    }

    public static ItemStack getTeraShard(RaidType raidType) {
        String type = raidType == null ? "NORMAL" : raidType.name();
        if (!List.of("FIGHTING", "FLYING", "POISON", "GROUND", "ROCK", "BUG", "GHOST", "STEEL",
            "FIRE", "WATER", "GRASS", "ELECTRIC", "PSYCHIC", "ICE", "DRAGON", "DARK", "FAIRY", "STELLAR").contains(type)) {
            type = "NORMAL";
        }
        return itemFromSupplier(ITEMS, type + "_TERA_SHARD");
    }

    public static ItemStack getMaxMushroom() {
        Object block = registryValue(BLOCKS, "MAX_MUSHROOM");
        if (!(block instanceof Block actualBlock)) {
            throw new IllegalStateException("Mega Showdown MAX_MUSHROOM is not a Minecraft block");
        }
        return actualBlock.asItem().getDefaultInstance();
    }

    private static ItemStack itemFromSupplier(String owner, String fieldName) {
        Object item = registryValue(owner, fieldName);
        if (item instanceof Item actualItem) return actualItem.getDefaultInstance();
        if (item instanceof Block block) return block.asItem().getDefaultInstance();
        throw new IllegalStateException(owner + "." + fieldName + " did not resolve to an item or block");
    }

    private static Object registryValue(String owner, String fieldName) {
        Object supplier = staticField(owner, fieldName);
        try {
            return supplier.getClass().getMethod("get").invoke(supplier);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not resolve " + owner + "." + fieldName, e);
        }
    }

    private static Object staticField(String owner, String fieldName) {
        try {
            Field field = Class.forName(owner).getField(fieldName);
            return field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not access " + owner + "." + fieldName, e);
        }
    }

    private static void applyEffects(Pokemon pokemon, String effectId, boolean isGmax) {
        Object effect = invokeStatic(EFFECT, "getEffect", effectId);
        invokeInstance(effect, "applyEffects", pokemon, isGmax ? List.of("dynamax_form=gmax") : List.of(), Optional.empty(), null);
    }

    private static Object invokeStatic(String owner, String methodName, Object... args) {
        try {
            for (Method method : Class.forName(owner).getMethods()) {
                if (method.getName().equals(methodName) && Modifier.isStatic(method.getModifiers()) && accepts(method, args)) {
                    return method.invoke(null, args);
                }
            }
            throw new NoSuchMethodException(owner + "." + methodName);
        } catch (InvocationTargetException e) {
            return throwCause(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not invoke " + owner + "." + methodName, e);
        }
    }

    private static Object invokeInstance(Object target, String methodName, Object... args) {
        try {
            for (Method method : target.getClass().getMethods()) {
                if (method.getName().equals(methodName) && !Modifier.isStatic(method.getModifiers()) && accepts(method, args)) {
                    return method.invoke(target, args);
                }
            }
            throw new NoSuchMethodException(target.getClass().getName() + "." + methodName);
        } catch (InvocationTargetException e) {
            return throwCause(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not invoke " + target.getClass().getName() + "." + methodName, e);
        }
    }

    private static boolean accepts(Method method, Object[] args) {
        Class<?>[] parameters = method.getParameterTypes();
        if (parameters.length != args.length) return false;
        for (int i = 0; i < parameters.length; i++) {
            if (args[i] == null) continue;
            Class<?> parameter = wrap(parameters[i]);
            if (!parameter.isInstance(args[i])) return false;
        }
        return true;
    }

    private static Class<?> wrap(Class<?> type) {
        if (!type.isPrimitive()) return type;
        if (type == float.class) return Float.class;
        if (type == int.class) return Integer.class;
        if (type == boolean.class) return Boolean.class;
        if (type == double.class) return Double.class;
        if (type == long.class) return Long.class;
        if (type == short.class) return Short.class;
        if (type == byte.class) return Byte.class;
        if (type == char.class) return Character.class;
        return type;
    }

    private static <T> T throwCause(Throwable cause) {
        if (cause instanceof RuntimeException runtimeException) throw runtimeException;
        if (cause instanceof Error error) throw error;
        throw new IllegalStateException(cause);
    }

    public static void updateBattleUI(PokemonBattle battle) {
        invokeStatic("com.github.yajatkaul.mega_showdown.battle.messaging.BattlePacketManager", "update", battle);
    }
}
