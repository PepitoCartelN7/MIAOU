//  Copyright (C) 2026  Louis-Clément Olivier, John Malkovitche, Tom Gutierrez, Laérian Bontinck

//  This program is free software: you can redistribute it and/or modify
//  it under the terms of the GNU General Public License as published by
//  the Free Software Foundation, either version 3 of the License, or
//  (at your option) any later version.

//  This program is distributed in the hope that it will be useful,
//  but WITHOUT ANY WARRANTY; without even the implied warranty of
//  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//  GNU General Public License for more details.

//  You should have received a copy of the GNU General Public License
//  along with this program.  If not, see <https://www.gnu.org/licenses/>.


import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.util.*;

import javazoom.jl.decoder.JavaLayerException;
import javazoom.jl.player.Player;

import java.nio.file.*;

import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;

/**
 * Lecteur MP3 pour la lecture de fichiers audio dans le bot Discord MIAOU.
 * 
 * Cette classe gère la lecture de fichiers MP3 via le channel discord ou la commande a été faite
 * on peut jouer des musiques ainsi qu'une liste de lecture préenregistrée.
 */
public class MP3Player {

    private MessageChannel channel;
    private boolean playing = false;

    boolean playingPreset = false;
    boolean playingList = false;




    Player player;

    private ArrayList<String> playlist = new ArrayList<>();

    private ArrayList<String> presetlist = new ArrayList<>();

    /**
     * Construit une nouvelle instance de MP3Player.
     * 
     * Initialise le lecteur avec le canal cible et charge la liste de présélections
     * à partir du répertoire "assets/download/playlist".
     *
     * @param channel le canal Discord où la commande du bot a été envoyée
     */
    public MP3Player(MessageChannel channel) {
        this.channel = channel;

        try {

            Path presetDir = Paths.get("assets/download/playlist");
            Files.list(presetDir)
                .filter(Files::isRegularFile)
                .map(p -> "assets/download/playlist/" + p.getFileName().toString())
                .forEach(presetlist::add);
                Collections.reverse(presetlist);
        } catch (java.io.IOException e) {
            System.out.println("Erreur quand on collecte les fichier de presetlist");
        }


    }

    /**
     * Joue un fichier MP3.
     * <p>
     * Arrête la lecture actuelle (si elle existe) et commence la lecture du nouveau fichier.
     *
     * @param filename le chemin d'accès au fichier MP3 à jouer
     */
    public synchronized void play(String filename) {
        try {
            if (player != null) {
                player.close();
            }
            player = new Player(new FileInputStream(filename));
            player.play();
        } catch (FileNotFoundException | JavaLayerException e) {
            e.printStackTrace();
        }
    }

    /**
     * Arrête la lecture audio en cours et vide la playlist.
     */
    public void stop() {
        playing = false;
        playingPreset = false;
        playingList = false;
        playlist.clear();
        presetlist.clear();
        if (player != null) {
            player.close();
        }
    }

    private String getDisplayName(String path) {
        String displayName = path;
        if (displayName.startsWith("assets/download/")) {
            displayName = displayName.substring("assets/download/".length());
        } else if (displayName.startsWith("assets/download/playlist/")) {
            displayName = displayName.substring("assets/download/playlist/".length());
        }
        if (displayName.endsWith(".mp3")) {
            displayName = displayName.substring(0, displayName.length() - 4);
        }
        return displayName;
    }

    /**
     * Joue tous les fichiers de la liste de lecture participative dans un thread séparé.
     * <p>
     * Parcourt la liste de lecture participative et joue chaque fichier séquentiellement
     * Exécute un script de nettoyage après chaque chanson.
     */
    public void play_list() {
        setPlayingList(true);
        playing = true;
        
        Thread playbackThread = new Thread(() -> {
            while ((!playlist.isEmpty()) && playing) {
                String current = playlist.get(0);  // ← Move this INSIDE the loop
                String displayName = getDisplayName(current);
                channel.sendMessage("la musique en cours est :" + displayName).queue();
                play(current);
                if (!playlist.isEmpty()) playlist.remove(0);
                
                // Run cleanup after song finishes
                try {
                    ProcessBuilder pb = new ProcessBuilder("bash", "./miaoudeur.sh", "-ro");
                    pb.directory(new java.io.File(System.getProperty("user.dir"), "src"));
                    pb.redirectErrorStream(true);
                    Process process = pb.start();
                    process.waitFor();
                } catch (Exception e) {
                    System.err.println("Error running cleanup command: " + e.getMessage());
                }
            }
            playing = false;
            try {
                ProcessBuilder pb = new ProcessBuilder("bash", "./miaoudeur.sh", "-c");
                pb.directory(new java.io.File(System.getProperty("user.dir"), "src"));
                pb.redirectErrorStream(true);
                Process process = pb.start();
                process.waitFor();
            } catch (Exception e) {
                System.err.println("Error running cleanup command: " + e.getMessage());
            }
        });
        playbackThread.setPriority(Thread.MAX_PRIORITY);
        playbackThread.start();
    }

    /**
     * Joue tous les fichiers de la liste préenregistrée dans un thread séparé.
     * <p>
     * Parcourt la liste préenregistrée et joue chaque fichier séquentiellement.
     */
    public void play_preset() {
                playing = true;
                setPlayingPreset(true);
                Thread playbackThread = new Thread(() -> {
                    while (!presetlist.isEmpty() && playingPreset) {
                        String track = presetlist.get(0);
                        String displayName = getDisplayName(track);
                        channel.sendMessage("La musique en cours est " + displayName).queue();
                        play(track);
                        if (!presetlist.isEmpty()) presetlist.remove(0);
                    }
                    playing = false;
                    setPlayingPreset(false);
                });
                playbackThread.setPriority(Thread.MAX_PRIORITY); // Give audio thread highest priority
                playbackThread.start();
    }

    public void skip() {
        if (player != null) {
            player.close();
        }
    }

    


    /**
     * Ajoute un fichier à la liste de lecture.
     *
     * @param filename le chemin d'accès du fichier MP3 à ajouter
     */
    public void addToList(String filename) {
        playlist.add(filename);
    }

    public boolean playlistEmpty() {
        return playlist.isEmpty();
    }


    public boolean isPlaying() {
        return playing;
    }


    public ArrayList<String> getPlayList() {
        return playlist;
    }

    public void setPlayList(ArrayList<String> playlist) {
        this.playlist = playlist;
    }

    /**
     * Clears the playlist.
     */
    public void clearPlaylist() {
        playlist.clear();
    }

    /**
     * Clears the preset list.
     */
    public void reloadPresetList() {

        presetlist.clear();
        try {

        Path presetDir = Paths.get("assets/download/playlist");
        Files.list(presetDir)
            .filter(Files::isRegularFile)
            .map(p -> "assets/download/playlist/" + p.getFileName().toString())
            .forEach(presetlist::add);
            Collections.reverse(presetlist);
        } catch (java.io.IOException e) {
            System.out.println("Erreur quand on collecte les fichier de presetlist");
        }
    }

    public ArrayList<String> getPresetList() {
        return presetlist;
    }

    public void setPresetList(ArrayList<String> presetlist) {
        this.presetlist = presetlist;
    }


    public void setPlaying(boolean playing) {
        this.playing = playing;
    }


    public boolean isPlayingPreset() {
        return playingPreset;
    }


    public void setPlayingPreset(boolean playingPreset) {
        this.playingPreset = playingPreset;
    }


    public boolean isPlayingList() {
        return playingList;
    }


    public void setPlayingList(boolean playingList) {
        this.playingList = playingList;
    }

    
    



    

    







    
}

  
