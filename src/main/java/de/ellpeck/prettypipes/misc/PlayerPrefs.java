package de.ellpeck.prettypipes.misc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.ellpeck.prettypipes.PrettyPipes;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;

public class PlayerPrefs {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static PlayerPrefs instance;

    public ItemOrder terminalItemOrder = ItemOrder.AMOUNT;
    public boolean terminalAscending;
    public boolean syncJei = true;

    public void save() {
        var file = PlayerPrefs.getFile();
        try (var writer = new FileWriter(file, false)) {
            PlayerPrefs.GSON.toJson(this, writer);
        } catch (IOException e) {
            PrettyPipes.LOGGER.warn("Failed to save player prefs", e);
        }
    }

    public static PlayerPrefs get() {
        if (PlayerPrefs.instance == null) {
            var file = PlayerPrefs.getFile();
            if (file.exists()) {
                try (var reader = new FileReader(file)) {
                    PlayerPrefs.instance = PlayerPrefs.GSON.fromJson(reader, PlayerPrefs.class);
                    return PlayerPrefs.instance;
                } catch (IOException e) {
                    PrettyPipes.LOGGER.warn("Failed to load player prefs", e);
                }
            }
            PlayerPrefs.instance = new PlayerPrefs();
        }
        return PlayerPrefs.instance;
    }

    private static File getFile() {
        var location = Minecraft.getInstance().gameDirectory;
        return new File(location, PrettyPipes.ID + "prefs");
    }

}
