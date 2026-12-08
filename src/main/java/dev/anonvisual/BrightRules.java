package dev.anonvisual;

/** Когда FullBright может работать. Не зависит от Minecraft. */
public final class BrightRules {
    public enum State { ON, MULTIPLAYER, DARKNESS }

    private BrightRules() {}

    /**
     * localWorld: мир запущен на этом компьютере; lan: он открыт для сети;
     * players: сколько игроков в мире; darkness: действует эффект «Тьма».
     */
    public static State state(boolean localWorld, boolean lan, int players, boolean darkness) {
        // с другими игроками полная яркость давала бы преимущество
        if (!localWorld || lan || players > 1) return State.MULTIPLAYER;
        return darkness ? State.DARKNESS : State.ON;
    }
}
