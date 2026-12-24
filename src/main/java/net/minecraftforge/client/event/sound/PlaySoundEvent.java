package net.minecraftforge.client.event.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.client.sound.SoundPool;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;

public class PlaySoundEvent extends SoundEvent {
    public final String name;
    public final SoundInstance sound;
    public final SoundSource category;
    public SoundInstance result;

    public PlaySoundEvent(SoundEngine manager, SoundInstance sound) {
        this(manager, sound, categoryOf(sound));
    }

    public PlaySoundEvent(SoundEngine manager, SoundInstance sound, SoundSource category) {
        super(manager);
        this.sound = sound;
        this.name = sound.getLocation().getPath();
        this.category = category;
        this.result = sound;
    }

    private static SoundSource categoryOf(SoundInstance sound) {
        SoundPool pool = Minecraft.getInstance().getSoundManager().get(sound.getLocation());
        return pool == null ? null : pool.getCategory();
    }
}
