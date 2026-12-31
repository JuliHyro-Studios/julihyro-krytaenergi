package com.julihyro.jke.neoforge;

import com.julihyro.jke.neoforge.block.CapacitorBlockEntity;
import com.julihyro.jke.neoforge.block.EnergyCableBlockEntity;
import com.julihyro.jke.neoforge.block.HeatGeneratorBlockEntity;
import com.julihyro.jke.neoforge.block.MetallurgicInfuserBlockEntity;
import com.julihyro.jke.neoforge.client.CapacitorBlockEntityRenderer;
import com.julihyro.jke.neoforge.client.EnergyCableBlockEntityRenderer;
import com.julihyro.jke.neoforge.client.CapacitorScreen;
import com.julihyro.jke.neoforge.client.HeatGeneratorBlockEntityRenderer;
import com.julihyro.jke.neoforge.client.HeatGeneratorScreen;
import com.julihyro.jke.neoforge.client.JkeClientEvents;
import com.julihyro.jke.neoforge.client.MetallurgicInfuserBlockEntityRenderer;
import com.julihyro.jke.neoforge.client.MetallurgicInfuserScreen;
import com.julihyro.jke.neoforge.generator.GeneratorDataReloadListener;
import com.julihyro.jke.neoforge.generator.heat.HeatGeneratorFuelRegistry;
import com.julihyro.jke.neoforge.item.CapacitorBlockItem;
import com.julihyro.jke.neoforge.network.JkeNetwork;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(JulihyroKrytaEnergiMod.MOD_ID)
public final class JulihyroKrytaEnergiMod {
    public static final String MOD_ID = "jke";

    public JulihyroKrytaEnergiMod(IEventBus modBus, Dist dist) {
        JkeRegistries.register(modBus);
        HeatGeneratorFuelRegistry.bootstrap();
        modBus.addListener(this::registerCapabilities);
        modBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(this::onAddReloadListeners);
        if (dist.isClient()) {
            modBus.addListener(this::registerScreens);
            modBus.addListener(this::registerRenderers);
            NeoForge.EVENT_BUS.addListener(JkeClientEvents::onMouseScroll);
            NeoForge.EVENT_BUS.addListener(JkeClientEvents::onRenderHighlight);
        }
    }

    private void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new GeneratorDataReloadListener());
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                JkeRegistries.CAPACITOR_BE.get(),
                CapacitorBlockEntity::getEnergyStorageForFace
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                JkeRegistries.METALLURGIC_INFUSER_BE.get(),
                MetallurgicInfuserBlockEntity::getEnergyStorageForFace
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                JkeRegistries.METALLURGIC_INFUSER_BE.get(),
                MetallurgicInfuserBlockEntity::getItemHandlerForFace
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                JkeRegistries.HEAT_GENERATOR_BE.get(),
                HeatGeneratorBlockEntity::getEnergyStorageForFace
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                JkeRegistries.HEAT_GENERATOR_BE.get(),
                HeatGeneratorBlockEntity::getItemHandlerForFace
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                JkeRegistries.ENERGY_CABLE_BE.get(),
                EnergyCableBlockEntity::getEnergyStorageForFace
        );
        event.registerItem(
                Capabilities.EnergyStorage.ITEM,
                (stack, ctx) -> ((CapacitorBlockItem) stack.getItem()).createEnergyStorage(stack),
                JkeRegistries.IRON_CAPACITOR_ITEM.get(),
                JkeRegistries.GOLD_CAPACITOR_ITEM.get(),
                JkeRegistries.DIAMOND_CAPACITOR_ITEM.get(),
                JkeRegistries.EMERALD_CAPACITOR_ITEM.get(),
                JkeRegistries.NETHERITE_CAPACITOR_ITEM.get(),
                JkeRegistries.NETHER_STAR_CAPACITOR_ITEM.get()
        );
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        JkeNetwork.register(event);
    }

    private void registerScreens(RegisterMenuScreensEvent event) {
        event.register(JkeRegistries.CAPACITOR_MENU.get(), CapacitorScreen::new);
        event.register(JkeRegistries.METALLURGIC_INFUSER_MENU.get(), MetallurgicInfuserScreen::new);
        event.register(JkeRegistries.HEAT_GENERATOR_MENU.get(), HeatGeneratorScreen::new);
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(JkeRegistries.CAPACITOR_BE.get(), CapacitorBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(JkeRegistries.METALLURGIC_INFUSER_BE.get(), MetallurgicInfuserBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(JkeRegistries.HEAT_GENERATOR_BE.get(), HeatGeneratorBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(JkeRegistries.ENERGY_CABLE_BE.get(), EnergyCableBlockEntityRenderer::new);
    }
}
