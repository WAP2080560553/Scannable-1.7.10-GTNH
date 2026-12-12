package li.cil.scannable.client;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;

/**
 * Plays the scanner's sounds.
 */
@SideOnly(Side.CLIENT)
public enum SoundManager {
    INSTANCE;

    private static final ResourceLocation CHARGE = new ResourceLocation(li.cil.scannable.api.API.MOD_ID, "scanner_charge");
    private static final ResourceLocation ACTIVATE = new ResourceLocation(li.cil.scannable.api.API.MOD_ID, "scanner_activate");

    private ISound chargingSound;

    public void playChargingSound() {
        stopChargingSound();
        chargingSound = PositionedSoundRecord.func_147673_a(CHARGE);
        Minecraft.getMinecraft().getSoundHandler().playSound(chargingSound);
    }

    public void stopChargingSound() {
        if (chargingSound != null) {
            Minecraft.getMinecraft().getSoundHandler().stopSound(chargingSound);
            chargingSound = null;
        }
    }

    public void playActivateSound() {
        Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.func_147673_a(ACTIVATE));
    }
}
