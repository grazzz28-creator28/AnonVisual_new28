package dev.anonvisual;

/** Расчёты для манекена: примерный урон и запас здоровья, который не заканчивается. */
public final class DummyLogic {
    public static final float MAX = 20f;

    private DummyLogic() {}

    /**
     * Примерный урон удара: оружие, сила и слабость, заряд атаки и крит.
     * Броня и зачарования не учитываются.
     */
    public static float damage(double base, double weapon, int strength, int weakness, float charge, boolean crit) {
        double raw = Math.max(0, base + weapon + 3 * strength - 4 * weakness);
        float c = Math.max(0f, Math.min(1f, charge));
        double result = raw * (0.2 + c * c * 0.8);
        return (float) (crit ? result * 1.5 : result);
    }

    /** Здоровье, от которого отнимается удар: опустевший запас сначала восполняется. */
    public static float before(float health) {
        return health <= 1f ? MAX : health;
    }

    /** Здоровье после удара. Ниже единицы не опускается, поэтому манекен не умирает. */
    public static float after(float health, float damage) {
        return Math.max(1f, before(health) - Math.max(0f, damage));
    }
}
