package com.donutstreamer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class Data {
    public static class Cite {
        public int id;
        public String reason;
        public double fine;
        public long time;
        public boolean paid;
    }

    // Streamer settings
    public boolean live = false;
    public String link = "";
    public boolean hideJoinLeave = false;
    public boolean mentionAlerts = true;

    // Citation settings
    public boolean lockWhenOwing = true;
    public double baseFine = 500, perCite = 250, maxFine = 50000;
    public List<String> blocked = new ArrayList<>(List.of("warp", "spawn", "event", "pvp", "duel", "arena", "koth"));
    public int nextId = 1;
    public Map<String, List<Cite>> cites = new HashMap<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("donutstreamer.json");
    public static Data I = new Data();

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data d = GSON.fromJson(Files.readString(FILE), Data.class);
                if (d != null) I = d;
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void save() {
        try { Files.writeString(FILE, GSON.toJson(I)); } catch (Exception e) { e.printStackTrace(); }
    }

    public List<Cite> of(String name) {
        return cites.computeIfAbsent(name.toLowerCase(), k -> new ArrayList<>());
    }

    public double owed(String name) {
        double t = 0;
        for (Cite c : of(name)) if (!c.paid) t += c.fine;
        return t;
    }

    public Cite issue(String name, String reason) {
        List<Cite> list = of(name);
        Cite c = new Cite();
        c.id = nextId++;
        c.reason = reason;
        c.fine = Math.min(maxFine, baseFine + perCite * list.size());
        c.time = System.currentTimeMillis();
        list.add(c);
        save();
        return c;
    }

    public void payAll(String name) {
        for (Cite c : of(name)) c.paid = true;
        save();
    }
}
