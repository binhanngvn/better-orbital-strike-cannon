package com.binhanngvn.betterorbitalstrike;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.tags.BlockTags;
import java.util.Set;

public final class TimeWorks {
    static Identifier id(String path){return Identifier.fromNamespaceAndPath("betterorbitalstrike",path);}
    public static final Item SHARD=item("time_shard",false);
    public static final Item GEAR=item("time_gear",false);
    public static final Item CLOCK=item("time_clock",true);
    private static Item item(String path,boolean clock){
        var key=ResourceKey.create(Registries.ITEM,id(path));
        var prop=new Item.Properties().setId(key);
        Item item=clock?new Item(prop.stacksTo(1)){
            @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
                ItemStack stack=player.getItemInHand(hand);
                if(Sequence.DEMO_COOLDOWNS&&player.getCooldowns().isOnCooldown(stack))return InteractionResult.FAIL;
                if(player instanceof ServerPlayer p){
                    Temporal.clock(p);
                    if(Sequence.DEMO_COOLDOWNS)player.getCooldowns().addCooldown(stack,6000);
                    award(p,"time_stop");
                }
                return InteractionResult.SUCCESS;
            }
        }:new Item(prop);
        return Registry.register(BuiltInRegistries.ITEM,key,item);
    }

    static void award(ServerPlayer p,String name){
        if(p==null)return;
        var a=p.level().getServer().getAdvancements().get(id(name));
        if(a!=null)p.getAdvancements().award(a,"trigger");
    }
    static void register(){
        Platform.network();
        LootTableEvents.MODIFY.register((key,table,source,registries)->{
            var id=key.identifier();
            if(!id.getNamespace().equals("minecraft")||!Set.of("chests/buried_treasure","chests/ancient_city","chests/end_city_treasure").contains(id.getPath()))return;
            table.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(.02f)).add(LootItem.lootTableItem(GEAR)));
            table.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(.04f)).add(LootItem.lootTableItem(SHARD)));
        });
        PlayerBlockBreakEvents.AFTER.register((level,player,pos,state,blockEntity)->{
            if(level.isClientSide()||player.getAbilities().instabuild||!player.hasCorrectToolForDrops(state))return;
            String ore=BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            if(ore.endsWith("_ore")&&level.getRandom().nextInt(50)==0&&
                    net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
                    level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(
                    net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH),player.getMainHandItem())==0)
                Block.popResource(level,pos,new ItemStack(SHARD));
        });
        Temporal.register();
    }
}
