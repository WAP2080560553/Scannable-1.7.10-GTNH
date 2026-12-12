package li.cil.scannable.client;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import li.cil.scannable.api.ScanResultProviderRegistry;
import li.cil.scannable.client.gui.GuiHandlerClient;
import li.cil.scannable.client.renderer.OverlayRenderer;
import li.cil.scannable.client.renderer.ScannerRenderer;
import li.cil.scannable.client.scanning.ScanResultProviderBlock;
import li.cil.scannable.client.scanning.ScanResultProviderEntity;
import li.cil.scannable.common.ProxyCommon;
import li.cil.scannable.common.Scannable;
import li.cil.scannable.common.item.ItemScannerModuleAnimal;
import li.cil.scannable.common.item.ItemScannerModuleBlockConfigurable;
import li.cil.scannable.common.item.ItemScannerModuleBlockFluid;
import li.cil.scannable.common.item.ItemScannerModuleBlockOreCommon;
import li.cil.scannable.common.item.ItemScannerModuleBlockOreGtNormal;
import li.cil.scannable.common.item.ItemScannerModuleBlockOreGtSmall;
import li.cil.scannable.common.item.ItemScannerModuleBlockOreRare;
import li.cil.scannable.common.item.ItemScannerModuleEntity;
import li.cil.scannable.common.item.ItemScannerModuleMonster;
import li.cil.scannable.common.item.ItemScannerModuleRange;
import li.cil.scannable.common.network.Network;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * Takes care of client-side only setup.
 */
public final class ProxyClient extends ProxyCommon {
    @Override
    public void preInit(final FMLPreInitializationEvent event) {
        super.preInit(event);

        registerScanResultProviders();
    }

    /**
     * Registers the scan result providers.
     * <p>
     * This has to happen on the client only: the providers walk the world and
     * render results, so they are {@code @SideOnly(CLIENT)} classes and would
     * crash the dedicated server if they were loaded there.
     */
    private static void registerScanResultProviders() {
        ScanResultProviderRegistry.register(ItemScannerModuleRange.class, ScanResultProviderBlock.INSTANCE);
        ScanResultProviderRegistry.register(ItemScannerModuleBlockOreCommon.class, ScanResultProviderBlock.INSTANCE);
        ScanResultProviderRegistry.register(ItemScannerModuleBlockOreRare.class, ScanResultProviderBlock.INSTANCE);
        ScanResultProviderRegistry.register(ItemScannerModuleBlockOreGtNormal.class, ScanResultProviderBlock.INSTANCE);
        ScanResultProviderRegistry.register(ItemScannerModuleBlockOreGtSmall.class, ScanResultProviderBlock.INSTANCE);
        ScanResultProviderRegistry.register(ItemScannerModuleBlockConfigurable.class, ScanResultProviderBlock.INSTANCE);
        ScanResultProviderRegistry.register(ItemScannerModuleBlockFluid.class, ScanResultProviderBlock.INSTANCE);
        ScanResultProviderRegistry.register(ItemScannerModuleAnimal.class, ScanResultProviderEntity.INSTANCE);
        ScanResultProviderRegistry.register(ItemScannerModuleMonster.class, ScanResultProviderEntity.INSTANCE);
        ScanResultProviderRegistry.register(ItemScannerModuleEntity.class, ScanResultProviderEntity.INSTANCE);
    }

    @Override
    public void init(final FMLInitializationEvent event) {
        super.init(event);

        NetworkRegistry.INSTANCE.registerGuiHandler(Scannable.instance, new GuiHandlerClient());

        MinecraftForge.EVENT_BUS.register(this);
        FMLCommonHandler.instance().bus().register(this);
    }

    @Override
    public void postInit(final FMLPostInitializationEvent event) {
        super.postInit(event);

        ScannerRenderer.INSTANCE.init();
    }

    // --------------------------------------------------------------------- //

    @SubscribeEvent
    public void onClientTick(final TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ScanManager.INSTANCE.onClientTick();
    }

    @SubscribeEvent
    public void onWorldRenderLast(final RenderWorldLastEvent event) {
        ScannerRenderer.INSTANCE.onWorldRender(event);
        ScanManager.INSTANCE.onRenderLast(event);
    }

    @SubscribeEvent
    public void onRenderOverlay(final RenderGameOverlayEvent.Post event) {
        OverlayRenderer.INSTANCE.onRenderOverlay(event);
    }

    @SubscribeEvent
    public void onConnectionClosed(final FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Network.INSTANCE.reset();
        ScanManager.INSTANCE.cancelScan();
    }
}
