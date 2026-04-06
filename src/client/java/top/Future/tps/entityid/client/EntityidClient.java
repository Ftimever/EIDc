package top.Future.tps.entityid.client;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;

import java.util.HashSet;
import java.util.Set;

public class EntityidClient implements ClientModInitializer {

    private boolean enabled = false;    
    private int maxEntityId = 0;
    private int minEntityId = Integer.MAX_VALUE;
    private Set<Integer> knownEntities = new HashSet<>();

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register(this::registerCommands);

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            // Reset state when joining a server
            resetState();
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            // Reset state when disconnecting from a server
            resetState();
        });

        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (!knownEntities.contains(entity.getId())) {
                knownEntities.add(entity.getId());
                int entityId = entity.getId();
                if (entityId > maxEntityId) {
                    maxEntityId = entityId;
                }
                if (entityId < minEntityId) {
                    minEntityId = entityId;
                }
                if (enabled) {
                    MinecraftClient minecraftClient = MinecraftClient.getInstance();
                    if (minecraftClient.player != null) {
                        String entityName = entity.getName().getString();
                        double x = entity.getX();
                        double y = entity.getY();
                        double z = entity.getZ();
                        minecraftClient.player.sendMessage(
                                Text.literal("New entity found: " + entityName + " (ID: " + entityId + ") at " + 
                                        String.format("%.2f, %.2f, %.2f", x, y, z)),
                                false
                        );
                    }
                }
            }
        });
    }

    private void registerCommands(CommandDispatcher<FabricClientCommandSource> dispatcher, CommandRegistryAccess registryAccess) {
        dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("entityid")
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("on")
                        .executes(context -> {
                            enabled = true;
                            context.getSource().sendFeedback(Text.literal("EntityID mod enabled"));
                            return 1;
                        })
                )
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("off")
                        .executes(context -> {
                            enabled = false;
                            context.getSource().sendFeedback(Text.literal("EntityID mod disabled"));
                            return 1;
                        })
                )
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("data")
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("maxentityid")
                                .executes(context -> {
                                    context.getSource().sendFeedback(Text.literal("Max Entity ID: " + maxEntityId));
                                    return 1;
                                })
                        )
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("minentityid")
                                .executes(context -> {
                                    String message = minEntityId == Integer.MAX_VALUE ? "No entities found" : "Min Entity ID: " + minEntityId;
                                    context.getSource().sendFeedback(Text.literal(message));
                                    return 1;
                                })
                        )
                )
        );
    }

    private void resetState() {
        enabled = false;
        maxEntityId = 0;
        minEntityId = Integer.MAX_VALUE;
        knownEntities.clear();
    }
}
