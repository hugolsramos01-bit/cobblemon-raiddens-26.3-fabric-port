package com.necro.raid.dens.common.showdown.events;

import com.necro.raid.dens.common.raids.RaidInstance;

public record TimerRaidEvent(int time) implements RaidEvent {
    @Override
    public void run(RaidInstance raid) {
        raid.initTimer(this.time);
    }
}
