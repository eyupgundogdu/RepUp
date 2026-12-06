package com.repup.service.generator;

import com.repup.domain.EquipmentAccess;
import com.repup.domain.Level;
import com.repup.domain.MovementPattern;

import java.util.Set;

/** What the generator needs to know about one catalogue exercise (no database types). */
public record CatalogueEntry(long id, String name, MovementPattern pattern, boolean compound, Level minLevel,
                             Set<EquipmentAccess> equipmentAccess, int sortOrder) {

    boolean fits(Level level, EquipmentAccess access) {
        return minLevel.compareTo(level) <= 0 && equipmentAccess.contains(access);
    }
}
