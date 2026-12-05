package ru.tempelstudio.WMVE.custom.Events;

import ru.tempelstudio.WMVE.custom.Utils.RegexHelper;
import ru.tempelstudio.WMVE.custom.data.ClientState;

import java.util.List;
import java.util.regex.Matcher;

public class AttackSpeedHandler {

    public static void tick (ClientState state) {
        List<String> playerStringList = state.playerStringList;
        Matcher attackSpeed = RegexHelper.ATTACK_SPEED.matcher(playerStringList.toString());
        if (attackSpeed.find()) state.attackSpeed = extractNumber(attackSpeed.group());

    }
    private static double extractNumber(String text) {
        return Double.parseDouble(
                text.replaceAll("[^0-9.]", "")
        );
    }
}
