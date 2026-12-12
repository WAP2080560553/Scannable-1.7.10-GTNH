package li.cil.scannable.common.config;

import io.netty.buffer.ByteBuf;

/**
 * Snapshot of the server's configuration, sent to clients on login so that all
 * players use the same settings.
 */
public final class ServerSettings {
    public boolean useEnergy;
    public int energyCapacityScanner;
    public int energyCostModuleRange;
    public int energyCostModuleAnimal;
    public int energyCostModuleMonster;
    public int energyCostModuleOreCommon;
    public int energyCostModuleOreRare;
    public int energyCostModuleOreGtNormal;
    public int energyCostModuleOreGtSmall;
    public int energyCostModuleBlock;
    public int energyCostModuleFluid;
    public int energyCostModuleEntity;
    public int scanFoodCost;
    public int scanHealthCost;
    public int baseScanRadius;
    public String[] blockBlacklist;
    public String[] oreBlacklist;
    public String[] oresCommon;
    public String[] oresRare;
    public String[] statesCommon;
    public String[] statesRare;
    public String[] oreColors;
    public String[] fluidBlacklist;
    public String[] fluidColors;
    public boolean enableGregTechOres;
    public String[] gregTechOreBlacklist;

    public void toBytes(final ByteBuf buffer) {
        buffer.writeBoolean(useEnergy);
        buffer.writeInt(energyCapacityScanner);
        buffer.writeInt(energyCostModuleRange);
        buffer.writeInt(energyCostModuleAnimal);
        buffer.writeInt(energyCostModuleMonster);
        buffer.writeInt(energyCostModuleOreCommon);
        buffer.writeInt(energyCostModuleOreRare);
        buffer.writeInt(energyCostModuleOreGtNormal);
        buffer.writeInt(energyCostModuleOreGtSmall);
        buffer.writeInt(energyCostModuleBlock);
        buffer.writeInt(energyCostModuleFluid);
        buffer.writeInt(energyCostModuleEntity);
        buffer.writeInt(scanFoodCost);
        buffer.writeInt(scanHealthCost);
        buffer.writeInt(baseScanRadius);
        writeStrings(buffer, blockBlacklist);
        writeStrings(buffer, oreBlacklist);
        writeStrings(buffer, oresCommon);
        writeStrings(buffer, oresRare);
        writeStrings(buffer, statesCommon);
        writeStrings(buffer, statesRare);
        writeStrings(buffer, oreColors);
        writeStrings(buffer, fluidBlacklist);
        writeStrings(buffer, fluidColors);
        buffer.writeBoolean(enableGregTechOres);
        writeStrings(buffer, gregTechOreBlacklist);
    }

    public static ServerSettings fromBytes(final ByteBuf buffer) {
        final ServerSettings settings = new ServerSettings();
        settings.useEnergy = buffer.readBoolean();
        settings.energyCapacityScanner = buffer.readInt();
        settings.energyCostModuleRange = buffer.readInt();
        settings.energyCostModuleAnimal = buffer.readInt();
        settings.energyCostModuleMonster = buffer.readInt();
        settings.energyCostModuleOreCommon = buffer.readInt();
        settings.energyCostModuleOreRare = buffer.readInt();
        settings.energyCostModuleOreGtNormal = buffer.readInt();
        settings.energyCostModuleOreGtSmall = buffer.readInt();
        settings.energyCostModuleBlock = buffer.readInt();
        settings.energyCostModuleFluid = buffer.readInt();
        settings.energyCostModuleEntity = buffer.readInt();
        settings.scanFoodCost = buffer.readInt();
        settings.scanHealthCost = buffer.readInt();
        settings.baseScanRadius = buffer.readInt();
        settings.blockBlacklist = readStrings(buffer);
        settings.oreBlacklist = readStrings(buffer);
        settings.oresCommon = readStrings(buffer);
        settings.oresRare = readStrings(buffer);
        settings.statesCommon = readStrings(buffer);
        settings.statesRare = readStrings(buffer);
        settings.oreColors = readStrings(buffer);
        settings.fluidBlacklist = readStrings(buffer);
        settings.fluidColors = readStrings(buffer);
        settings.enableGregTechOres = buffer.readBoolean();
        settings.gregTechOreBlacklist = readStrings(buffer);
        return settings;
    }

    private static void writeStrings(final ByteBuf buffer, final String[] values) {
        final String[] safe = values == null ? new String[0] : values;
        buffer.writeInt(safe.length);
        for (final String value : safe) {
            final byte[] bytes = (value == null ? "" : value).getBytes(java.nio.charset.StandardCharsets.UTF_8);
            buffer.writeInt(bytes.length);
            buffer.writeBytes(bytes);
        }
    }

    private static String[] readStrings(final ByteBuf buffer) {
        final int length = buffer.readInt();
        final String[] values = new String[length];
        for (int i = 0; i < length; i++) {
            final int byteLength = buffer.readInt();
            final byte[] bytes = new byte[byteLength];
            buffer.readBytes(bytes);
            values[i] = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        }
        return values;
    }
}
