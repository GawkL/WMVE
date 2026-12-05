package ru.tempelstudio.WMVE.custom.Events;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import ru.tempelstudio.WMVE.custom.data.ClientState;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class PlayerListHandler {
    private static List<PlayerInfo> playerList = new ArrayList<>();
    private static List<String> playerStringList = new ArrayList<>();

    public static List<String> playerStringList () {
        ClientPacketListener networkHandler = Minecraft.getInstance().getConnection();
        if (networkHandler != null) {
            playerList = networkHandler.getOnlinePlayers()
                    .stream()
                    .toList();
            playerStringList = playerList.stream()
                    .map(PlayerInfo::getTabListDisplayName)
                    .filter(Objects::nonNull)
                    .map(Component::getString)
                    .map(String::strip)
                    .toList();
        }
        return playerStringList;
    }
}
