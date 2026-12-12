package vbsdmgcal.io;

public enum UnitRole {
    ATTACKER(".attacker", "Attackers", "Attacker File (*.attacker)"),
    DEFENDER(".defender", "Defenders", "Defender File (*.defender)");

    public final String ext, dir, filterLabel;

    UnitRole(String ext, String dir, String filterLabel) {
        this.ext = ext; this.dir = dir; this.filterLabel = filterLabel;
    }

    public String filterPattern() { return "*" + ext; }

    public static UnitRole fromFileName(String name) {
        for (UnitRole r : values())
            if (name.endsWith(r.ext)) return r;
        return null;
    }
}