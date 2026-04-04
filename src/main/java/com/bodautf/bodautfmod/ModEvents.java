package com.bodautf.bodautfmod;

import java.util.List;
import java.util.Set;
import java.util.HashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "bodautfmod", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ModEvents {

    private static int timer = 0;
    private static int maxHusks = 10;
    private static int segBetHusk = 30; //Cantidad de segundos entre que genera cada Husk
    private static final Set<BlockPos> estructurasVisitadas = new HashSet<>();

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        // Solo ejecutamos al final del tick y en el lado del servidor
        if (event.phase == TickEvent.Phase.END) {
            timer++;

            if (timer >= (segBetHusk * 20)) {
                timer = 0;

                // Obtenemos todos los jugadores conectados al servidor, sin importar la dimensión
                var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
                if (server == null) return;

                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    ServerLevel level = player.serverLevel();
                    BlockPos pos = player.blockPosition();


//                    System.out.println("[DEBUG]: Procesando a " + player.getName().getString() + " en " + level.dimension().location());

                    Structure miEstructura = level.registryAccess()
                            .registryOrThrow(Registries.STRUCTURE)
                            .get(new ResourceLocation("bodautfmod", "boda_culera"));

                    if (miEstructura != null) {
                        // Verificamos si el jugador está en el bioma correcto
                        if (level.getBiome(pos).is(Biomes.DESERT)) {

                            var structureStart = level.structureManager().getStructureAt(pos, miEstructura);
                            if (structureStart.isValid()) {
//                                System.out.println("[DEBUG]: ¡Estructura validada! Llamando a intentarSpawneo");
                                intentarSpawneo(level, pos, miEstructura);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void intentarSpawneo(ServerLevel level, BlockPos pos, Structure miEstructura) {
        AABB areaBusqueda = new AABB(pos).inflate(20); // Radio de 20 bloques

        // Contamos cuántos Husks con pechera hay
        List<Husk> invitados = level.getEntitiesOfClass(Husk.class, areaBusqueda,
                husk -> husk.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.LEATHER_CHESTPLATE);

        var structureStart = level.structureManager().getStructureAt(pos, miEstructura);
        BlockPos estructuraPos = structureStart.getBoundingBox().getCenter();

        if (invitados.isEmpty() && !estructurasVisitadas.contains(estructuraPos)) {
//            System.out.println("[DEBUG]: Entra en 1er intento");
            // Genera 5 y guarda la posición para no repetir
            for(int i = 0; i < 5; i++) {
                BlockPos spawnPosAleatorio = pos.offset(level.random.nextInt(30) - 15, 0, level.random.nextInt(30) - 15);
                spawnHuskConTraje(level, spawnPosAleatorio);
            }
            estructurasVisitadas.add(estructuraPos);
        } else if (invitados.size() < maxHusks) {
//            System.out.println("[DEBUG]: Entra en flujo normal");
            // Solo genera de 1 en 1 si ya fue visitada o si quedan algunos vivos
            BlockPos spawnPosAleatorio = pos.offset(level.random.nextInt(30) - 15, 0, level.random.nextInt(30) - 15);
            spawnHuskConTraje(level, spawnPosAleatorio);
        }
    }

    private static void spawnHuskConTraje(ServerLevel level, BlockPos pos) {
        // Buscamos la superficie (Y) para que no spawnee bajo tierra o en el aire
        BlockPos spawnPos = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, pos);

        Husk husk = EntityType.HUSK.create(level);
        if (husk != null) {
            husk.moveTo(spawnPos.getX(), spawnPos.getY(), spawnPos.getZ(), 0, 0);

            // Creamos el equipamiento
            ItemStack pechera = new ItemStack(Items.LEATHER_CHESTPLATE);
            ItemStack pantalones = new ItemStack(Items.LEATHER_LEGGINGS);
            ItemStack botas = new ItemStack(Items.LEATHER_BOOTS);

            ((DyeableLeatherItem)pechera.getItem()).setColor(pechera, 16777215); // Blanco
            ((DyeableLeatherItem)pantalones.getItem()).setColor(pantalones, 16777215); // Blanco
            ((DyeableLeatherItem)botas.getItem()).setColor(botas, 1908001); // Negro

            husk.setItemSlot(EquipmentSlot.CHEST, pechera);
            husk.setItemSlot(EquipmentSlot.LEGS, pantalones);
            husk.setItemSlot(EquipmentSlot.FEET, botas);

            // Evitamos que se quemen (aunque el Husk ya es inmune) y quitamos armas
            husk.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            husk.setDropChance(EquipmentSlot.CHEST, 0.0f);

            level.addFreshEntity(husk);
        }
    }

}
