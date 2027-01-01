package net.minecraftforge.common;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.text.LiteralText;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ForgeHooks {
    static final Pattern URL_PATTERN = Pattern.compile("((?:[a-z0-9]{2,}:\\/\\/)?(?:(?:[0-9]{1,3}\\.){3}[0-9]{1,3}|(?:[-\\w_\\.]{1,}\\.[a-z]{2,}?))(?::[0-9]{1,5})?.*?(?=[!\"\u00A7 \n]|$))", Pattern.CASE_INSENSITIVE);

    public static Component newChatWithLinks(String string) {
        return newChatWithLinks(string, true);
    }

    public static Component newChatWithLinks(String string, boolean allowMissingHeader) {
        Component ichat = null;
        Matcher matcher = URL_PATTERN.matcher(string);
        int lastEnd = 0;
        while (matcher.find()) {
            int start = matcher.start();
            int end = matcher.end();
            String part = string.substring(lastEnd, start);
            if (!part.isEmpty()) ichat = append(ichat, new LiteralText(part));
            lastEnd = end;
            String url = string.substring(start, end);
            Component link = new LiteralText(url);
            try {
                if (new URI(url).getScheme() == null) {
                    if (!allowMissingHeader) {
                        ichat = append(ichat, link);
                        continue;
                    }
                    url = "http://" + url;
                }
            } catch (Exception e) {
                ichat = append(ichat, link);
                continue;
            }
            link.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url));
            link.getStyle().setUnderlined(true);
            link.getStyle().setColor(ChatFormatting.BLUE);
            ichat = append(ichat, link);
        }
        String end = string.substring(lastEnd);
        if (ichat == null) ichat = new LiteralText(end);
        else if (!end.isEmpty()) ichat.append(new LiteralText(end));
        return ichat;
    }

    public static String getPlayerDisplayName(Player player, String username) {
        PlayerEvent.NameFormat event = new PlayerEvent.NameFormat(player, username);
        MinecraftForge.EVENT_BUS.post(event);
        return event.displayname;
    }

    private static Component append(Component chat, Component part) {
        return chat == null ? part : chat.append(part);
    }

    public static int getTotalArmorValue(Player player) {
        return player.getArmorProtection();
    }

    public static void onLivingJump(LivingEntity entity) {
    }

    public static boolean onPlayerAttackTarget(Player player, Entity target) {
        return !MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(player, target));
    }

    public static float onLivingHurt(LivingEntity entity, DamageSource source, float amount) {
        LivingHurtEvent event = new LivingHurtEvent(entity, source, amount);
        return MinecraftForge.EVENT_BUS.post(event) ? 0 : event.ammount;
    }
}
