package ru.tempelstudio.WMVE.custom.Events;

import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import ru.tempelstudio.WMVE.custom.Utils.RegexHelper;
import ru.tempelstudio.WMVE.custom.data.ClientState;

public class DungeonDetector {
    public static void detectDungeon (Minecraft client, ClientState state) {
        // Убедимся, что клиент и игрок существуют (могут быть null во время загрузки мира)
        if (client == null || client.level == null) {
            state.inDungeon = false;
            return;
        }
        state.inDungeon = RegexHelper.DUNGEON.matcher(state.playerStringList.toString()).find();
        }
    }
