package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.manager.entity;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.math.vector.Rotation3fc;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.mapping.MappingRegistry;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.util.HytaleUtil;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.manager.hytale.interaction.InteractionContext;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.manager.hytale.interaction.InteractionExtractorResponse;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.manager.hytale.interaction.InteractionManager;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.entity.Entity;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.entity.TextEntity;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.entity.goal.impl.ParabolicMoveGoal;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.handler.minecraft.data.item.ItemStackUtil;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.network.player.MinecraftClientConnection;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.util.reflection.FieldAccessor;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.util.reflection.MethodAccessor;
import io.github.bignoobwastaken.minecraftjavatohytaleserver.hytaledev.util.reflection.Reflections;
import net.kyori.adventure.key.Key;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.geysermc.mcprotocollib.protocol.data.game.entity.EquipmentSlot;
import org.geysermc.mcprotocollib.protocol.data.game.entity.metadata.Pose;
import org.geysermc.mcprotocollib.protocol.data.game.level.sound.BuiltinSound;
import org.geysermc.mcprotocollib.protocol.data.game.level.sound.SoundCategory;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundCooldownPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundSoundEntityPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.ClientboundRemoveEntitiesPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.player.ClientboundSetHealthPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.level.ClientboundSoundPacket;
import org.joml.Vector3d;
import com.hypixel.hytale.protocol.*;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.entity.ItemUtils;
import com.hypixel.hytale.server.core.entity.LivingEntity;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.knockback.KnockbackComponent;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCalculatorSystems;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.DamageEntityInteraction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.combat.DamageCalculator;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.combat.DamageClass;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.combat.DamageEffects;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.combat.Knockback;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import it.unimi.dsi.fastutil.objects.Object2FloatMap;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class EntityManager {
    public static final EntityManager INSTANCE = new EntityManager();

    private EntityManager() {}

    public void handleEntityUpdate(MinecraftClientConnection connection, int entityId, ComponentUpdate[] components) {
        if (connection.getNetworkId() == entityId) {
            handleOwnConnection(connection, components);
            return;
        }

        boolean isEntitySpawned = connection.isEntitySpawned(entityId);
        if (!isEntitySpawned) addEntity(connection, entityId, components);
        else updateEntity(connection, entityId, components);
    }

    public void removeEntities(MinecraftClientConnection connection, int[] entityIds) {
        ClientboundRemoveEntitiesPacket packet = new ClientboundRemoveEntitiesPacket(entityIds);
        connection.getSession().send(packet);
        connection.removeEntities(entityIds);
    }

    public void handleOwnConnection(MinecraftClientConnection connection, ComponentUpdate[] components) {
        for (ComponentUpdate componentUpdate : components) {
            switch (componentUpdate) {
                /*case EntityEffectsUpdate effectsUpdate: //
                    for (EntityEffectUpdate entityEffectUpdate : effectsUpdate.entityEffectUpdates) {
                        System.out.println("effect: " + entityEffectUpdate.id);
                        System.out.println(EntityEffect.getAssetMap().getAsset(entityEffectUpdate.id).getId());
                        System.out.println("infinite: " + entityEffectUpdate.infinite);
                        System.out.println("time: " + entityEffectUpdate.remainingTime);
                    }
                    break;*/
                case TransformUpdate transformUpdate1:
                    ModelTransform transformUpdate = transformUpdate1.transform;

                    assert transformUpdate.position != null;
                    assert transformUpdate.bodyOrientation != null;
                    connection.respawn(
                            transformUpdate.position.x,
                            transformUpdate.position.y,
                            transformUpdate.position.z,
                            transformUpdate.bodyOrientation.yaw,
                            transformUpdate.bodyOrientation.pitch
                    );
                    break;
                case EntityStatsUpdate entityStatsUpdate:
                    EntityStatUpdate[] healthUpdates = entityStatsUpdate.entityStatUpdates.get(DefaultEntityStatTypes.getHealth());
                    if (healthUpdates == null) continue;
                    float health = connection.getHealth();
                    for (EntityStatUpdate statUpdate : healthUpdates) {
                        switch (statUpdate) {
                            case EntityStatInitUpdate update -> connection.setHealth(update.value);
                            case EntityStatSetUpdate update -> connection.setHealth(update.value);
                            case EntityStatResetUpdate update -> connection.setHealth(100);
                            case EntityStatAddUpdate update -> connection.setHealth(health + update.amount);
                            /*case PutModifier -> {
                                System.out.println("amount modifier: " + statUpdate.modifier.amount);
                                System.out.println("type modifier: " + statUpdate.modifier.calculationType.name());
                            }*/
                            default -> {}
                        }
                    }

                    if (connection.getHealth() <= 0) {
                        ClientboundSoundEntityPacket deathSoundPacket = new ClientboundSoundEntityPacket(BuiltinSound.from(1250), SoundCategory.from(7), connection.getNetworkId(), 1, 1, 0);
                        connection.getSession().send(deathSoundPacket);
                        PlayerRef playerRef = connection.getPlayerRef();
                        Ref<EntityStore> entityRef = playerRef.getReference();
                        assert entityRef != null;
                        Store<EntityStore> store = entityRef.getStore();
                        store.getExternalData().getWorld().execute(() -> DeathComponent.respawn(store, entityRef));
                        /*GameEventPacket respawnScreenPacket = new GameEventPacket(11, 1);
                        connection.getChannel().writeAndFlush(respawnScreenPacket);

                        CombatDeathPacket deathPacket = new CombatDeathPacket(connection.getNetworkId(), "You died!");
                        connection.getChannel().writeAndFlush(deathPacket);*/
                    } else {
                        ClientboundSetHealthPacket healthPacket = new ClientboundSetHealthPacket(connection.getHealth()/5, 20, 0);
                        connection.getSession().send(healthPacket);
                    }

                    break;
                default:
                    break;
            }

        }
    }

    public void addEntity(MinecraftClientConnection connection, int entityId, ComponentUpdate[] components) {
        Store<EntityStore> entityStore = Objects.requireNonNull(connection.getPlayerRef().getReference()).getStore();
        Entity entity = new Entity(entityId);
        connection.addSpawnedEntity(entityId, entity);

        entityStore.getExternalData().getWorld().execute(() -> {
            String possibleHologram = null;
            String assetId = null;
            List<ComponentUpdate> updates = new ArrayList<>();

            for (ComponentUpdate component : components) {
                updates.add(component);
                switch (component) {
                    case NameplateUpdate nameplateUpdate:
                        possibleHologram = nameplateUpdate.text;
                        entity.setCustomName(possibleHologram);
                        break;
                    case EntityStatsUpdate entityStatsUpdate:
                        EntityStatUpdate[] healthUpdates = entityStatsUpdate.entityStatUpdates.get(DefaultEntityStatTypes.getHealth());
                        if (healthUpdates == null) continue;
                        float health = entity.getHealth();
                        for (EntityStatUpdate statUpdate : healthUpdates) {
                            switch (statUpdate) {
                                case EntityStatInitUpdate update -> connection.setHealth(update.value);
                                case EntityStatSetUpdate update -> connection.setHealth(update.value);
                                case EntityStatResetUpdate update -> connection.setHealth(100);
                                case EntityStatAddUpdate update -> connection.setHealth(health + update.amount);
                                default -> {}
                            }
                        }

                        break;
                    case ModelUpdate modelUpdate:
                        Model model = modelUpdate.model;
                        if (model == null) continue;
                        assetId = model.assetId;
                        int entityType = MappingRegistry.INSTANCE.getEntityMapper().getMapping(assetId);
                        entity.setType(entityType);
                        assert assetId != null;
                        if (assetId.equalsIgnoreCase("player")) {
                            Ref<EntityStore> targetPlayer = entityStore.getExternalData().getRefFromNetworkId(entityId);
                            assert targetPlayer != null;
                            PlayerRef targetPlayerRef = entityStore.getComponent(targetPlayer, PlayerRef.getComponentType());

                            assert targetPlayerRef != null;
                            entity.setUuid(targetPlayerRef.getUuid());
                        }
                        break;
                    case TransformUpdate transformUpdate1:
                        ModelTransform transformUpdate = transformUpdate1.transform;
                        Position position = transformUpdate.position;
                        assert position != null;
                        entity.setX(position.x);
                        entity.setY(position.y);
                        entity.setZ(position.z);
                        assert transformUpdate.bodyOrientation != null;
                        assert transformUpdate.lookOrientation != null;
                        HytaleUtil.MinecraftYawPitch rotation = HytaleUtil.getMinecraftYawPitch(transformUpdate.bodyOrientation.yaw, transformUpdate.lookOrientation.pitch);
                        float headYaw = HytaleUtil.getMinecraftYaw(transformUpdate.lookOrientation.yaw);
                        entity.setRotation(rotation.mcYaw(), rotation.mcPitch());
                        entity.setHeadYaw(headYaw);
                        break;
                    case EquipmentUpdate equipmentUpdate:
                        String mainHand = equipmentUpdate.rightHandItemId;
                        String offHand = equipmentUpdate.leftHandItemId;
                        String[] armor = equipmentUpdate.armorIds;

                        if (mainHand != null) entity.setEquipment(EquipmentSlot.MAIN_HAND, ItemStackUtil.fromHytaleItemId(mainHand));
                        if (offHand != null) entity.setEquipment(EquipmentSlot.OFF_HAND, ItemStackUtil.fromHytaleItemId(offHand));

                        if (armor != null) {
                            for (int i=0; i<armor.length; i++) {
                                String piece = armor[i];
                                if (piece == null || piece.isEmpty()) piece = "Empty";
                                EquipmentSlot type = EquipmentSlot.fromId(5-i);
                                entity.setEquipment(type, ItemStackUtil.fromHytaleItemId(piece));
                            }
                        }

                        break;
                    case ItemUpdate itemUpdate:
                        ItemWithAllMetadata item = itemUpdate.item;
                        entity.setType(71);
                        entity.setItem(ItemStackUtil.fromHytale(item));
                        break;

                    default:
                        break;
                }
            }

            if (possibleHologram != null && assetId != null && assetId.equalsIgnoreCase("Projectile")) {
                TextEntity textEntity = new TextEntity(entityId);
                textEntity.setPosition(entity.getX(), entity.getY(), entity.getZ());
                textEntity.setText(possibleHologram);
                textEntity.setFace((byte) 1);
                textEntity.setLineWidth(Integer.MAX_VALUE);
                textEntity.setBackgroundColor(0, 0, 0, 0);

                connection.addSpawnedEntity(entityId, textEntity);
                textEntity.spawn(connection);
                return;
            }


            connection.addSpawnedEntity(entityId, entity);
            entity.spawn(connection);
        });
    }

    public void updateEntity(MinecraftClientConnection connection, int entityId, ComponentUpdate[] components) {
        Entity entity = connection.getSpawnedEntity(entityId);
        if (entity == null) return;
        if (entity.getType() == -1) return;

        for (ComponentUpdate component : components) {
            switch (component) {
                case EquipmentUpdate equipmentUpdate:
                    String mainHand = equipmentUpdate.rightHandItemId;
                    String offHand = equipmentUpdate.leftHandItemId;
                    String[] armor = equipmentUpdate.armorIds;

                    if (mainHand != null) entity.setEquipment(EquipmentSlot.MAIN_HAND, ItemStackUtil.fromHytaleItemId(mainHand));
                    if (offHand != null) entity.setEquipment(EquipmentSlot.OFF_HAND, ItemStackUtil.fromHytaleItemId(offHand));

                    if (armor != null) {
                        for (int i=0; i<armor.length; i++) {
                            String piece = armor[i];
                            if (piece == null || piece.isEmpty()) piece = "Empty";
                            EquipmentSlot type = EquipmentSlot.fromId(5-i);
                            entity.setEquipment(type, ItemStackUtil.fromHytaleItemId(piece));
                        }
                    }

                    entity.sendEquipment(connection);
                    break;
                case EntityStatsUpdate entityStatsUpdate:
                    EntityStatUpdate[] healthUpdates = entityStatsUpdate.entityStatUpdates.get(DefaultEntityStatTypes.getHealth());
                    if (healthUpdates == null) continue;

                    for (EntityStatUpdate statUpdate : healthUpdates) {
                        switch (statUpdate) {
                            case EntityStatResetUpdate update -> {
                                entity.setHealth(100);
                                entity.despawn(connection);
                                entity.spawn(connection);
                                entity.sendMetadata(connection);
                            }
                            default -> {}
                        }
                    }

                    break;
                case TransformUpdate transformUpdate1:
                    ModelTransform transformUpdate = transformUpdate1.transform;
                    Position position = transformUpdate.position;
                    assert position != null;
                    teleportEntity(connection, entity, position.x, position.y, position.z, transformUpdate);
                    break;
                case MovementStatesUpdate movementStatesUpdate:
                    MovementStates movementStates = movementStatesUpdate.movementStates;
                    entity.setOnGround(movementStates.onGround);

                    Pose pose;
                    if (movementStates.swimming) pose = Pose.SWIMMING;
                    else if (movementStates.crouching) pose = Pose.SNEAKING;
                    else if (movementStates.gliding) pose = Pose.FALL_FLYING;
                    else pose = Pose.STANDING;

                    entity.setPose(pose);
                    entity.sendMetadata(connection);
                    break;
                case CombatTextUpdate textUpdate:
                    TextEntity textEntity = new TextEntity(ThreadLocalRandom.current().nextInt(5_000_000, 10_000_000));
                    textEntity.setText(textUpdate.text);
                    textEntity.setFace((byte) 1);
                    textEntity.setBackgroundColor(0, 0, 0, 0);
                    textEntity.setPosition(entity.getX(), entity.getY() + 2, entity.getZ());
                    textEntity.spawn(connection);

                    double angle = ThreadLocalRandom.current().nextDouble(0, Math.PI * 2);
                    double radius = ThreadLocalRandom.current().nextDouble(0.5, 1.5);
                    ParabolicMoveGoal goal = getGoal(textEntity, angle, radius);
                    goal.setConnection(connection);
                    goal.setEntity(textEntity);
                    goal.setEndRunnable(() -> textEntity.despawn(connection));
                    goal.init();

                    break;
                default:
                    break;
            }
        }
    }

    @NonNullDecl
    private static ParabolicMoveGoal getGoal(TextEntity textEntity, double angle, double radius) {
        double endX = textEntity.getX() + Math.cos(angle) * radius;
        double endZ = textEntity.getZ() + Math.sin(angle) * radius;
        double endY = textEntity.getY() + 0.75;

        return new ParabolicMoveGoal(
                new Vector3d(textEntity.getX(), textEntity.getY(), textEntity.getZ()),
                new Vector3d(endX, endY, endZ),
                0.5,
                1000L
        );
    }

    public void teleportEntity(MinecraftClientConnection connection, Entity entity, double x, double y, double z, ModelTransform transformUpdate) {
        double prevX = entity.getX();
        double prevY = entity.getY();
        double prevZ = entity.getZ();

        double deltaX = x - prevX;
        double deltaY = y - prevY;
        double deltaZ = z - prevZ;

        boolean positionChanged = deltaX != 0 || deltaY != 0 || deltaZ != 0;
        boolean mustTeleport = Math.abs(deltaX) > 7.9 || Math.abs(deltaY) > 7.9 || Math.abs(deltaZ) > 7.9;

        assert transformUpdate.bodyOrientation != null;
        float yaw = HytaleUtil.getMinecraftYaw(transformUpdate.bodyOrientation.yaw);
        assert transformUpdate.lookOrientation != null;
        float pitch = HytaleUtil.getMinecraftPitch(transformUpdate.lookOrientation.pitch);
        float headYaw = HytaleUtil.getMinecraftYaw(transformUpdate.lookOrientation.yaw);

        if (mustTeleport) {
            entity.teleport(
                    connection,
                    org.cloudburstmc.math.vector.Vector3d.from(x, y, z),
                    org.cloudburstmc.math.vector.Vector3d.from(deltaX, deltaY, deltaZ),
                    yaw, pitch
            );
        } else if (positionChanged) {
            entity.moveAndRot(connection, x, y, z, yaw, pitch);
        } else {
            entity.rotate(connection, yaw, pitch);
        }

        entity.rotateHead(connection, headYaw);
    }

    private static final FieldAccessor<DamageCalculator> DAMAGE_CALCULATOR_FIELD = Reflections.getField(DamageEntityInteraction.class, DamageCalculator.class);
    private static final FieldAccessor<DamageEffects> DAMAGE_EFFECTS_FIELD = Reflections.getField(DamageEntityInteraction.class, DamageEffects.class);
    private static final FieldAccessor<DamageEntityInteraction.EntityStatOnHit[]> ENTITY_STAT_ON_HIT_FIELD = Reflections.getField(DamageEntityInteraction.class, DamageEntityInteraction.EntityStatOnHit[].class);
    private static final MethodAccessor CALC_KNOCKBACK_AND_ARMOR_METHOD = Reflections.getMethod(
            DamageEntityInteraction.class,
            DamageClass.class,
            Object2FloatMap.class,
            Ref.class,
            Ref.class,
            float[].class,
            double[].class,
            ComponentAccessor.class
    );

    public void hitEntity(MinecraftClientConnection connection, int entityId) {
        Ref<EntityStore> attackerRef = connection.getPlayerRef().getReference();
        assert attackerRef != null;
        Store<EntityStore> entityStore = attackerRef.getStore();
        World world = entityStore.getExternalData().getWorld();
        Ref<EntityStore> targetRef = entityStore.getExternalData().getRefFromNetworkId(entityId);

        if (targetRef == null || !attackerRef.isValid() || !targetRef.isValid()) return;

        world.execute(() -> {
            LivingEntity playerEntity = entityStore.getComponent(attackerRef, Player.getComponentType());
            Vector3d attackerPos = entityStore.getComponent(attackerRef, TransformComponent.getComponentType()).getPosition();
            Vector3d targetPos = entityStore.getComponent(targetRef, TransformComponent.getComponentType()).getPosition();

            InventoryComponent.Hotbar hotbar = entityStore.getComponent(attackerRef, InventoryComponent.Hotbar.getComponentType());
            if (hotbar == null) return;

            com.hypixel.hytale.server.core.inventory.ItemStack hand = InventoryComponent.getItemInHand(entityStore, attackerRef);

            Item item = hand != null ? hand.getItem() : null;
            String itemId = item != null ? item.getId() : "Empty";

            Map<String, String> interactionVars = item != null ? item.getInteractionVars() : new HashMap<>();

            String interactionId = item != null ? item.getInteractions().get(InteractionType.Primary) : "*Empty_Interactions_Primary";
            if (interactionId == null) return;

            RootInteraction rootInteraction = RootInteraction.getAssetMap().getAsset(interactionId);
            if (rootInteraction == null) return;

            Interaction mainInteraction = InteractionManager.getInteractionFromRoot(rootInteraction);

            long currentTime = System.currentTimeMillis();
            float cooldown = rootInteraction.getCooldown() == null ? 0.35F : rootInteraction.getCooldown().cooldown;

            if (connection.getItemIdsCooldowns().containsKey(itemId)) {
                if (currentTime < connection.getItemIdsCooldowns().get(itemId)) {
                    ClientboundSoundPacket soundPacket = new ClientboundSoundPacket(BuiltinSound.from(1243), SoundCategory.from(7), targetPos.x, targetPos.y, targetPos.z, 1, 1, 0);
                    connection.getSession().send(soundPacket);
                    return;
                };
            }

            long invalidUntil = currentTime + (long) (cooldown * 1000);
            connection.getItemIdsCooldowns().put(itemId, invalidUntil);

            ClientboundCooldownPacket cooldownPacket = new ClientboundCooldownPacket(Key.key("slot:" + hotbar.getActiveSlot()), (int)(cooldown*20));
            connection.getSession().send(cooldownPacket);

            InteractionExtractorResponse result = InteractionManager.INSTANCE.extract(new InteractionContext(connection, interactionVars), mainInteraction);
            if (result.interaction() == null || !(result.interaction() instanceof DamageEntityInteraction)) return;

            DamageEntityInteraction damageInteraction = (DamageEntityInteraction) result.interaction();

            result.interactionPath().forEach(i -> InteractionManager.INSTANCE.playInteraction(connection, i, InteractionType.Primary));

            ClientboundSoundPacket soundPacket = new ClientboundSoundPacket(BuiltinSound.from(1245), SoundCategory.from(7), targetPos.x, targetPos.y, targetPos.z, 1, 1, 0);
            connection.getSession().send(soundPacket);

            DamageCalculator damageCalculator = DAMAGE_CALCULATOR_FIELD.get(damageInteraction);

            DamageEffects damageEffects = DAMAGE_EFFECTS_FIELD.get(damageInteraction);
            DamageEntityInteraction.EntityStatOnHit[] entityStatsOnHit = ENTITY_STAT_ON_HIT_FIELD.get(damageInteraction);

            if (damageCalculator == null) return;

            Object2FloatMap<DamageCause> damageMap = damageCalculator.calculateDamage(1);

            if (damageMap == null || damageMap.isEmpty()) return;

            float[] armorDamageModifiers = new float[]{0.0F, 1.0F};
            double[] knockbackMultiplier = new double[]{1.0};

            CALC_KNOCKBACK_AND_ARMOR_METHOD.invoke(null,
                    damageCalculator.getDamageClass(),
                    damageMap,
                    targetRef,
                    attackerRef,
                    armorDamageModifiers,
                    knockbackMultiplier,
                    entityStore
            );

            KnockbackComponent knockbackComponent = null;
            if (damageEffects != null && damageEffects.getKnockback() != null) {
                knockbackComponent = entityStore.getComponent(targetRef, KnockbackComponent.getComponentType());
                if (knockbackComponent == null) {
                    knockbackComponent = new KnockbackComponent();
                    entityStore.putComponent(targetRef, KnockbackComponent.getComponentType(), knockbackComponent);
                }

                Knockback knockback = damageEffects.getKnockback();

                HeadRotation attackerHeadRotation = entityStore.getComponent(attackerRef, HeadRotation.getComponentType());
                Rotation3fc attackerDirection = attackerHeadRotation != null ?
                        attackerHeadRotation.getRotation() : Rotation3f.ZERO;

                Vector3d knockbackVec = knockback.calculateVector(
                        attackerPos,
                        targetPos,
                        attackerDirection.yaw()
                ).mul(knockbackMultiplier[0]);

                knockbackComponent.setVelocity(knockbackVec);
                knockbackComponent.setVelocityType(knockback.getVelocityType());
                knockbackComponent.setVelocityConfig(knockback.getVelocityConfig());
                knockbackComponent.setDuration(knockback.getDuration());
            }

            Damage.EntitySource source = new Damage.EntitySource(attackerRef);

            com.hypixel.hytale.server.core.inventory.ItemStack itemInHand =
                    ItemUtils.canApplyItemStackPenalties(attackerRef, entityStore) ? hand : null;

            Damage[] hits = DamageCalculatorSystems.queueDamageCalculator(
                    world,
                    damageMap,
                    targetRef,
                    null,
                    source,
                    itemInHand
            );

            if (hits.length > 0) {
                Damage firstDamage = hits[0];

                DamageCalculatorSystems.Sequence sequentialHits = new DamageCalculatorSystems.Sequence();
                DamageCalculatorSystems.DamageSequence seq = new DamageCalculatorSystems.DamageSequence(
                        sequentialHits,
                        damageCalculator
                );
                seq.setEntityStatOnHit(entityStatsOnHit);
                firstDamage.putMetaObject(DamageCalculatorSystems.DAMAGE_SEQUENCE, seq);

                if (damageEffects != null) {
                    damageEffects.addToDamage(firstDamage);
                }

                for (Damage damageEvent : hits) {
                    if (knockbackComponent != null) {
                        damageEvent.putMetaObject(Damage.KNOCKBACK_COMPONENT, knockbackComponent);
                    }

                    float damageValue = damageEvent.getAmount();
                    damageValue += armorDamageModifiers[0];
                    damageEvent.setAmount(damageValue * Math.max(0.0F, armorDamageModifiers[1]));

                    entityStore.invoke(targetRef, damageEvent);
                }
            }
        });
    }
}