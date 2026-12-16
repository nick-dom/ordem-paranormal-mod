package br.com.ordemparanormal.common.data;

import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Aplica os efeitos periódicos das maldições ativas em um jogador.
 * As maldições ativas ficam no persistentData do jogador, tag
 * "ordemparanormal_maldicoes": ListTag de { "id": <rl>, "timer": <ticks> }.
 * Chamado a cada 20 ticks (ver MaldicaoEvents em OPEvents-like bus) — o timer
 * de cada maldição conta em passos de 1 tick de jogo por chamada de passo.
 */
public final class MaldicaoManager {
    public static final String KEY = "ordemparanormal_maldicoes";
    private static final int STEP_TICKS = 20; // roda 1x por segundo

    private MaldicaoManager() {}

    public static void aplicar(ServerPlayer player, String id) {
        CompoundTag root = player.getPersistentData();
        ListTag list = root.getList(KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            if (list.getCompound(i).getString("id").equals(id)) return; // já ativa
        }
        CompoundTag t = new CompoundTag();
        t.putString("id", id);
        t.putInt("timer", 0);
        list.add(t);
        root.put(KEY, list);
    }

    public static boolean remover(ServerPlayer player, String id) {
        CompoundTag root = player.getPersistentData();
        ListTag list = root.getList(KEY, Tag.TAG_COMPOUND);
        boolean removed = list.removeIf(t -> ((CompoundTag) t).getString("id").equals(id));
        if (removed) root.put(KEY, list);
        return removed;
    }

    public static List<String> listar(ServerPlayer player) {
        List<String> out = new ArrayList<>();
        for (Tag t : player.getPersistentData().getList(KEY, Tag.TAG_COMPOUND)) {
            out.add(((CompoundTag) t).getString("id"));
        }
        return out;
    }

    /** Passo de tick (chamado a cada 20 ticks do servidor para cada jogador). */
    public static void tick(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        ListTag list = root.getList(KEY, Tag.TAG_COMPOUND);
        if (list.isEmpty()) return;
        boolean changed = false;
        Random rng = new Random();
        List<Tag> keep = new ArrayList<>();
        for (Tag tag : list) {
            CompoundTag t = (CompoundTag) tag;
            String id = t.getString("id");
            JsonObject m = MaldicaoLoader.MALDICOES.get(ResourceLocation.tryParse(id));
            if (m == null) { changed = true; continue; } // maldição removida do datapack
            int timer = t.getInt("timer") + STEP_TICKS;
            int periodo = m.get("periodo_ticks").getAsInt();
            if (timer >= periodo) {
                timer = 0;
                executarEfeitos(player, m, rng);
            }
            t.putInt("timer", timer);
            keep.add(t);
        }
        if (changed || keep.size() != list.size()) {
            ListTag nova = new ListTag();
            nova.addAll(keep);
            root.put(KEY, nova);
        } else {
            root.put(KEY, list);
        }
    }

    private static void executarEfeitos(ServerPlayer player, JsonObject m, Random rng) {
        var level = player.serverLevel();
        for (var e : m.getAsJsonArray("efeitos")) {
            String spec = e.getAsString();
            String[] parts = spec.split(":", 4);
            switch (parts[0]) {
                case "effect" -> {
                    // effect:<namespace:id>:<amplificador>:<ticks>
                    if (parts.length >= 4) {
                        ResourceLocation rl = ResourceLocation.tryParse(parts[1] + ":" + parts[2]);
                        var holder = rl == null ? null : BuiltInRegistries.MOB_EFFECT.getHolder(rl).orElse(null);
                        if (holder != null) {
                            String[] tail = parts[3].split(":");
                            int amp = Integer.parseInt(tail[0]);
                            int ticks = Integer.parseInt(tail[1]);
                            player.addEffect(new MobEffectInstance(holder, ticks, amp));
                        }
                    }
                }
                case "fire" -> player.igniteForSeconds(Integer.parseInt(parts[1]) / 20f);
                case "damage" -> {
                    // damage:<dado>:<lados>  — dano direto (fonte genérica)
                    int dano = br.com.ordemparanormal.common.Dice.rollExpr(rng,
                            Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), 0);
                    player.hurt(level.damageSources().magic(), dano);
                }
                case "message" -> player.sendSystemMessage(Component.literal("§5[OP] " + parts[1]));
            }
        }
    }
}
