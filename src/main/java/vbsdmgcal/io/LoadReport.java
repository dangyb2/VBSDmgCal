package vbsdmgcal.io;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class LoadReport {
    private final List<String> notes = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();
    private final Set<String> unmappedSkills = new TreeSet<>();

    public void note(String message) {
        notes.add(message);
    }

    public void error(String kind, String name, Exception e) {
        errors.add(kind + " '" + name + "': " + e);
    }

    public void unmappedSkill(String name) {
        unmappedSkills.add(name);
    }

    public void print() {
        notes.forEach(System.out::println);
        errors.forEach(System.err::println);
        if (!unmappedSkills.isEmpty())
            System.err.println("Unmapped skills: " + unmappedSkills);
    }
    public boolean hasProblems() { return !errors.isEmpty() || !unmappedSkills.isEmpty(); }

    public String summary() {
        StringBuilder sb = new StringBuilder();
        errors.forEach(e -> sb.append(e).append('\n'));
        if (!unmappedSkills.isEmpty()) sb.append("Unmapped skills: ").append(unmappedSkills);
        return sb.toString();
    }
}