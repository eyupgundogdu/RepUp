package com.repup.domain;

/** Where the user trains. Each catalogue exercise says which of these it works with. */
public enum EquipmentAccess {
    FULL_GYM("Full gym", "Barbells, machines, cables and dumbbells"),
    DUMBBELLS("Dumbbells only", "A pair of adjustable dumbbells and a bench"),
    BODYWEIGHT("Bodyweight / home", "No equipment, maybe a pull-up bar");

    private final String label;
    private final String hint;

    EquipmentAccess(String label, String hint) {
        this.label = label;
        this.hint = hint;
    }

    public String getLabel() { return label; }
    public String getHint() { return hint; }
}
