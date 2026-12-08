package dev.anonvisual;

/** Одна метка. Сохраняется в настройках мода. */
public class Waypoint {
    public String name = "Метка";
    public int x, y, z;
    public int color = 0x8B7CFF;
    public boolean visible = true;
    public String world = "";     // сохранение или сервер
    public String dimension = ""; // Верхний мир, Незер, Энд

    public Waypoint() {}
}
