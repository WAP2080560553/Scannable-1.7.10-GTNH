package li.cil.scannable.common.network.message;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import li.cil.scannable.common.config.ServerSettings;
import li.cil.scannable.common.config.Settings;

/**
 * Sends the server's settings to a client.
 */
public final class MessageConfig implements IMessage {
    private ServerSettings settings;

    public MessageConfig() {
    }

    public MessageConfig(final ServerSettings settings) {
        this.settings = settings;
    }

    @Override
    public void fromBytes(final ByteBuf buffer) {
        settings = ServerSettings.fromBytes(buffer);
    }

    @Override
    public void toBytes(final ByteBuf buffer) {
        final ServerSettings safe = settings == null ? new ServerSettings() : settings;
        safe.toBytes(buffer);
    }

    public static final class Handler implements IMessageHandler<MessageConfig, IMessage> {
        @Override
        public IMessage onMessage(final MessageConfig message, final MessageContext context) {
            Settings.setServerSettings(message.settings);
            return null;
        }
    }
}
