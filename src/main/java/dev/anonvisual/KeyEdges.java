package dev.anonvisual;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** Замечает момент нажатия назначенных клавиш. Не зависит от Minecraft. */
public final class KeyEdges {
    private final Set<String> held = new HashSet<>();

    /**
     * binds: функция -> клавиша. Возвращает функции, чьи клавиши только что нажали.
     * allowed = false, пока открыт чат или меню: нажатия не действуют, но запоминаются,
     * чтобы удерживаемая клавиша не сработала после закрытия окна.
     */
    public List<String> update(Map<String, String> binds, Predicate<String> down, boolean allowed) {
        Set<String> now = new HashSet<>();
        for (String key : binds.values()) {
            if (key != null && down.test(key)) now.add(key);
        }
        List<String> fired = new ArrayList<>();
        if (allowed) {
            for (Map.Entry<String, String> bind : binds.entrySet()) {
                if (now.contains(bind.getValue()) && !held.contains(bind.getValue())) fired.add(bind.getKey());
            }
        }
        held.clear();
        held.addAll(now);
        return fired;
    }

    /** Только что назначенная клавиша ещё зажата и не должна сразу сработать. */
    public void hold(String key) {
        held.add(key);
    }
}
