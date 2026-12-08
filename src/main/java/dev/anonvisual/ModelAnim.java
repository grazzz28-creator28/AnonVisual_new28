package dev.anonvisual;

/**
 * Анимация частей персонажа: добавка к базовому положению (повороты в радианах, сдвиг в пикселях).
 * Возвращает {dPitch, dYaw, dRoll, dY, dZ}.
 */
public final class ModelAnim {
    private static final float[] ZERO = new float[5];

    private ModelAnim() {}

    public static float[] pose(String name, float swing, float amp, float age, float headYaw, float headPitch,
                               boolean sneak, float attack) {
        float[] r = new float[5];
        float walk = (float) Math.cos(swing * 0.6662f);
        float walkB = (float) Math.cos(swing * 0.6662f + Math.PI);
        switch (name) {
            case "head" -> {
                r[1] = (float) Math.toRadians(headYaw);
                r[0] = (float) Math.toRadians(headPitch);
                if (sneak) r[3] = 4.2f;
            }
            case "body" -> {
                if (sneak) {
                    r[0] = 0.5f;
                    r[3] = 3.2f;
                }
                r[1] = attack > 0 ? (float) Math.sin(Math.sqrt(attack) * Math.PI * 2) * 0.2f : 0;
            }
            case "armR", "armL" -> {
                boolean right = name.equals("armR");
                r[0] = (right ? walkB : walk) * 2f * amp * 0.5f + (float) Math.sin(age * 0.067f * (right ? 1 : -1)) * 0.05f;
                r[2] = (right ? 1 : -1) * ((float) Math.cos(age * 0.09f) * 0.05f + 0.05f);
                if (sneak) {
                    r[0] += 0.4f;
                    r[3] = 3.2f;
                }
                if (right && attack > 0) {
                    float a = 1 - (1 - attack) * (1 - attack) * (1 - attack);
                    r[0] += -((float) Math.sin(a * Math.PI) * 1.2f + (float) Math.sin(attack * Math.PI) * 0.4f);
                    r[1] += (float) Math.sin(Math.sqrt(attack) * Math.PI * 2) * 0.4f;
                }
            }
            case "legR" -> {
                r[0] = walk * 1.4f * amp;
                if (sneak) {
                    r[0] += -0.1f;
                    r[4] = 4f;
                    r[3] = 0.2f;
                }
            }
            case "legL" -> {
                r[0] = walkB * 1.4f * amp;
                if (sneak) {
                    r[0] += -0.1f;
                    r[4] = 4f;
                    r[3] = 0.2f;
                }
            }
            case "wingR" -> r[1] = -(float) Math.sin(age * 0.12f) * 0.12f;
            case "wingL" -> r[1] = (float) Math.sin(age * 0.12f) * 0.12f;
            default -> {
                if (name.startsWith("ear")) {
                    r[2] = (float) Math.sin(age * 0.08f + name.length()) * 0.06f + walk * amp * 0.1f;
                    return r;
                }
                if (name.startsWith("tail")) {
                    float k = name.equals("tail") ? 1f : 1.6f;
                    r[1] = (float) Math.sin(age * 0.1f + (name.equals("tail") ? 0 : 0.8f)) * 0.12f * k + walk * amp * 0.25f;
                    r[0] = (float) Math.sin(age * 0.07f) * 0.04f;
                    return r;
                }
                return ZERO;
            }
        }
        return r;
    }
}
