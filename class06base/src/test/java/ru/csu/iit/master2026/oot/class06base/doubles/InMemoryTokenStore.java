package ru.csu.iit.master2026.oot.class06base.doubles;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Фейк: работающая реализация с упрощением — в памяти, без базы и без срока жизни. */
class InMemoryTokenStore implements TokenStore {

    private final Map<String, String> owners = new HashMap<>();
    private int next = 1;

    @Override
    public String issue(String userId) {
        String token = "t" + next++;
        owners.put(token, userId);
        return token;
    }

    @Override
    public Optional<String> redeem(String token) {
        return Optional.ofNullable(owners.remove(token));
    }
}
