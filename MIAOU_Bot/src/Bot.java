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


import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.LinkedList;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.events.session.ReadyEvent;

/**
 * Gestionnaire d'événements Discord pour le bot MIAOU.
 * <p>
 * Cette classe gère les messages reçus sur Discord et route les commandes
 * vers les méthodes appropriées en utilisant l'annotation @Command.
 */
public class Bot extends ListenerAdapter {

	private MP3Player player;
	private Queue<String> download_queue = new LinkedList<>();
	private String to_download_playlist = new String();
	private boolean downloading = false;

    private String guild_ID = "492020198136872970";
    private String logs_channel_ID = "1577375074732875807";
    private String miaou_channel_ID = "496439085569802260";
	private MessageChannel logs_channel;
	private MessageChannel miaou_channel;

	@Override
	public void onReady(ReadyEvent event) {
		this.logs_channel = event.getJDA().getGuildById(guild_ID).getTextChannelById(logs_channel_ID);
		this.miaou_channel = event.getJDA().getGuildById(guild_ID).getTextChannelById(miaou_channel_ID);
		logs_channel.sendMessage("MIAOU online").queue();
	}

	/**
	 * Traite les messages reçus sur Discord.
	 * <p>
	 * Écoute les messages commençant par "!miaou" et dirige les commandes
	 * vers les méthodes annotées avec @Command correspondantes.
	 *
	 * @param event l'événement de message reçu
	 */	@Override
	public void onMessageReceived(MessageReceivedEvent event) {
		if (event.getAuthor().isBot())
			return;
		Message message = event.getMessage();
		String content = message.getContentRaw();

		// Only process messages that start with !miaou
		if (!content.startsWith("!miaou ")) {
			return;
		}

		// Print the author + message in the logs
		logs_channel.sendMessage("AUTHOR : " + event.getAuthor().getName() + " MESSAGE : " + content).queue();

		// Extract the command name from the message
		String commandName = "";
		String[] parts = content.substring("!miaou ".length()).split("\\s+", 2);
		if (parts.length > 0) {
			commandName = parts[0];
		}

		String finalCommandName = commandName;

		// On prend toutes les méthodes de la classe
		Method[] allMethods = this.getClass().getDeclaredMethods();
		
		Arrays.stream(allMethods)
				// On garde celles qui ont l'annotation Command
				.filter(method -> method.isAnnotationPresent(Command.class))
				// On check que la méthode a bien le bon nombre d'arguments
				.filter(method -> {
					Class<?>[] paramTypes = method.getParameterTypes();
					// Soit 1 param (MessageReceivedEvent) soit 2 params (MessageReceivedEvent,
					// String[])
					if (paramTypes.length == 1) {
						if (!paramTypes[0].equals(MessageReceivedEvent.class)) {
							throw new IllegalStateException(
									"@Command method " + method.getName() +
											" must have MessageReceivedEvent as first parameter");
						}
					} else if (paramTypes.length == 2) {
						if (!paramTypes[0].equals(MessageReceivedEvent.class)
								|| !paramTypes[1].equals(String[].class)) {
							throw new IllegalStateException(
									"@Command method " + method.getName() +
											" must have (MessageReceivedEvent, String[]) as parameters");
						}
					} else {
						throw new IllegalStateException(
								"@Command method " + method.getName() +
										" must have either (MessageReceivedEvent) or (MessageReceivedEvent, String[]) as parameters");
					}
					return true;
				})
				// On vérifie que le nom de la méthode correspond (case-insensitive)
				.filter(method -> method.getName().equalsIgnoreCase(finalCommandName))
				// On prend la première, si y'en a deux y'a un problème de toute façon
				.findFirst()
				.ifPresentOrElse(
						// Si on trouve une commande
						method -> {
							try {
								method.setAccessible(true);

								// Si on attends des arguments
								if (method.getParameterCount() == 2) {
									// On choppe le reste du message
									String prefix = "!miaou " + method.getName().toLowerCase();
									String argsString = content.length() > prefix.length()
											? content.substring(prefix.length()).trim()
											: "";
									String[] args = argsString.isEmpty() ? new String[0] : argsString.split("\\s+");
									method.invoke(this, event, args);
								} else {
									method.invoke(this, event);
								}
							} catch (Exception e) {
								e.printStackTrace();
							}
						},
						// Sinon, on indique qu'on peut run "help"
						() -> event.getChannel()
								.sendMessage("Miaou ? (la commande \"" + finalCommandName
										+ "\" n'existe pas, utilisez \"!miaou help\" pour une liste des commandes)")
								.queue());
	}

	@Retention(RetentionPolicy.RUNTIME)
	private @interface Command {
		/**
		 * Description de la commande (affichée dans l'aide).
		 */
		String description() default "No description provided";

		/**
		 * Arguments attendus par la commande (affichés dans l'aide).
		 */
		String args() default "";
	}

	/**
	 * Commande Ping - répond avec Pong!
	 * @param event l'événement du message reçu
	 */
	@Command(description = "Répond avec Pong!")
	private void Ping(MessageReceivedEvent event) {
		System.out.println("Pong!");
		event.getChannel().sendMessage("Miaou ! (Pong!)").queue();
	}















	/**
	 * Commande Help - affiche la liste de toutes les commandes disponibles.
	 * Génère un message formaté contenant toutes les commandes avec leurs
	 * descriptions et arguments attendus.
	 *
	 * @param event l'événement du message reçu
	 */
	@Command(description = "Affiche la liste de toutes les commandes disponibles")
	private void Help(MessageReceivedEvent event) {
		StringBuilder helpMessage = new StringBuilder("### __Miaou : (Les commandes disponibles sont:)__\n\n");

// On choppe toutes les commandes (sans la commande ping)
        List<Method> commandMethods = Arrays.stream(this.getClass().getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(Command.class))
                .filter(method -> !method.getName().equalsIgnoreCase("ping"))
				// J'ai rarement écrit un filtre aussi bullshit mais putain c'est beau
				.sorted((m1, m2) -> {
					// Put Help first, then sort alphabetically, Credit at the end
					if (m1.getName().equalsIgnoreCase("help"))
						return -1;
					if (m2.getName().equalsIgnoreCase("help"))
						return 1;
					if (m1.getName().equalsIgnoreCase("credit"))
						return 1;
					if (m2.getName().equalsIgnoreCase("credit"))
						return -1;
					return m1.getName().compareToIgnoreCase(m2.getName());
				})
				.toList();

		// Construction du message
		for (Method method : commandMethods) {
			Command cmd = method.getAnnotation(Command.class);
			String cmdName = method.getName().toLowerCase();
			String args = cmd.args().isEmpty() ? "" : " " + cmd.args();

			helpMessage.append("• `!miaou ").append(cmdName).append(args).append("`\n");
			helpMessage.append("  ").append(cmd.description()).append("\n\n");
		}

		event.getChannel().sendMessage(helpMessage.toString()).queue();
	}





	/**
	 * Commande Play - télécharge et ajoute un fichier à la playlist.
	 * Accepte une URL YouTube, la télécharge en MP3, l'ajoute à la liste de lecture
	 * et commence la lecture si aucune autre n'est en cours.
	 *
	 * @param event l'événement du message reçu
	 * @param args les arguments de la commande (URL YouTube)
	 */
	@Command(description = "Ajoute un fichier MP3 à la playlist et le joue", args = "<filename>")
	private void Play(MessageReceivedEvent event, String[] args) {
	    MessageChannel channel = event.getChannel();
	
	    if (args.length == 0) {
	        channel.sendMessage("Miaou ? (il faut spécifier un fichier à jouer)").queue();
	        return;
	    }
	
	    if (player == null) {
	        player = new MP3Player(miaou_channel);
	    }
	
	    if (player.isPlayingPreset()) {
			player.stop();
	    }
	
	    String youtubeUrl = String.join(" ", args);

	    channel.sendMessage("Téléchargement...").queue();

		download_queue.add(youtubeUrl);

		if (downloading == false) {
			downloading = true;
			Download(channel, event);
		}
	
	}




	/**
	 * Commande ShowList - affiche la liste de lecture actuelle.
	 * Affiche les fichiers en attente de lecture avec la piste actuellement
	 * en lecture mise en évidence.
	 *
	 * @param event l'événement du message reçu
	 * @param args les arguments de la commande (non utilisés)
	 */
	@Command(description = "Display la playlist")
	private void ShowList(MessageReceivedEvent event, String[] args) {

		MessageChannel channel = event.getChannel();

		
        if (player == null || (player.getPlayList().isEmpty() && player.getPresetList().isEmpty())) {
            channel.sendMessage("La liste de lecture est vide").queue();
            return;
        }

		if (player.isPlayingList()) {
		
        	ArrayList<String> playlist = player.getPlayList();
		
        	StringBuilder sb = new StringBuilder("**Playlist:**\n\n");
        	for (int i = 0; i < playlist.size(); i++) {
        	    String song = playlist.get(i);
			
			
        	    song = song.replace("assets/", "").replace(".mp3","");
			
        	    if (i == 0) {
        	        sb.append("▶ **Currently playing:** ").append(song).append("\n");
        	    } else {
        	        sb.append(i).append(". ").append(song).append("\n");
        	    }
        	}
		
        	channel.sendMessage(sb.toString()).queue();
		
		} else if (player.isPlayingPreset()) {

			ArrayList<String> presetlist = player.getPresetList();
		
        	StringBuilder sb = new StringBuilder("**Playlist:**\n\n");
        	for (int i = 0; i < presetlist.size(); i++) {
        	    String song = presetlist.get(i);
			
			
        	    song = song.replace("assets/", "").replace(".mp3","");
			
        	    if (i == 0) {
        	        sb.append("▶ **Currently playing:** ").append(song).append("\n");
        	    } else {
        	        sb.append(i).append(". ").append(song).append("\n");
        	    }
        	}
		
        	channel.sendMessage(sb.toString()).queue();
		}
	}
    

	

	/**
	 * Commande PreSetList - lance la liste de présélections préenregistrée.
	 * Joue tous les fichiers contenus dans le répertoire de présélections
	 * de manière séquentielle.
	 *
	 * @param event l'événement du message reçu
	 * @param args les arguments de la commande (non utilisés)
	 */
	@Command(description = "lance la playlist préenregistrée")
	private void PreSetList(MessageReceivedEvent event, String[] args) {

            MessageChannel channel = event.getChannel();

            
            if (player == null) {
                player = new MP3Player(channel);
            }

			player.reloadPresetList();

            if (player.isPlayingList()) {
				player.stop();
				player.clearPlaylist();
            }

			player.setPlayingPreset(true);
            
            player.play_preset();
	}

	/**
	 * Commande Stop - arrête la lecture audio en cours.
	 * Arrête la lecture de musique et la liste de lecture en cours.
	 *
	 * @param event l'événement du message reçu
	 * @param args les arguments de la commande (non utilisés)
	 */
	@Command(description = "arrête tout")
	private void Stop(MessageReceivedEvent event, String[] args) {

            MessageChannel channel = event.getChannel();

            if (player == null) {
                channel.sendMessage("Miaou ? Pas de musique en cours actuellement").queue();
                return;
            }

			if (!player.isPlaying()) {
				channel.sendMessage("Miaou ? Pas de musique en cours actuellement").queue();
                return;
			}

            download_queue.clear();
            player.stop();
			channel.sendMessage("Musique arrêtée, Miaou :(").queue();

	}


	/**
	 * Commande Skip - Passe a la chanson suivante.
	 * Arrête la lecture de musique et la liste de lecture en cours.
	 *
	 * @param event l'événement du message reçu
	 * @param args les arguments de la commande (non utilisés)
	 */
	@Command(description = "Passe a la chanson suivante")
	private void Skip(MessageReceivedEvent event, String[] args) {
		MessageChannel channel = event.getChannel();

		if (player == null && (!player.isPlaying() && !player.isPlayingPreset())) {
			channel.sendMessage("Pas de musique en cours").queue();
			return;
		}

		player.skip();
		channel.sendMessage("Miaou ! Chanson suivante.").queue();

	}

	/**
	 * Commande setPlayList - Supprime l'ancienne playlist et en télécharge une nouvelle.
	 * Arrête la lecture de musique et la liste de lecture en cours.
	 *
	 * @param event l'événement du message reçu
	 * @param args les arguments de la commande (non utilisés)
	 */
	@Command(description = "Change la playlist préenregistrée")
	private void SetPlayList(MessageReceivedEvent event, String[] args) {
		MessageChannel channel = event.getChannel();

		if (player != null && player.isPlayingPreset()) {
			Stop(event, args);
			channel.sendMessage("Lecture de la liste préenregistrée arretée, relancez la après le téléchargement de la nouvelle liste").queue();
		}

		String playlistUrl = String.join(" ", args);
		channel.sendMessage("Téléchargement d'une nouvelle liste préenregistrée...").queue();



		to_download_playlist = playlistUrl;
		DownloadPlayList(channel, event);
	}

	/**
	 * Envoie un message contenant les Crédits du software
	 *
	 * @param event l'événement du message reçu
	 * @param args les arguments de la commande (non utilisés)
	 */
	@Command(description = "Crédits")
	private void Credit(MessageReceivedEvent event, String[] args) {

		MessageChannel channel = event.getChannel();
		 
    	 
		channel.sendMessage("MIAOU (MIAOU Is An Orchestral Unifier) \nDéveloppé par Louis-Clément Olivier, Laérian Bontinck, Jean Pierre (John Malkovitche), Tom Guttierez. \nDéveloppé sous la license GNU GPL 3").queue();

		
	}


	/**
	 * Traite la file de téléchargement en arrière-plan.
	 * Lance un script de téléchargement pour chaque URL dans la file d'attente,
	 * puis ajoute les fichiers téléchargés à la liste de lecture.
	 * S'exécute dans un thread séparé.
	 *
	 * @param channel le canal Discord pour envoyer les notifications
	 */
	private void Download(MessageChannel channel, MessageReceivedEvent event) {
	    new Thread(() -> {
	        System.out.println("Le thread se lance");
	        while (!download_queue.isEmpty()) {
	            String currentUrl = download_queue.remove();
	            try {
	                String projectRoot = System.getProperty("user.dir");
	                String scriptPath = new java.io.File(projectRoot, "src/miaoudeur.sh").getAbsolutePath();


					
					// Clear last.tmp before download so success is detectable even for duplicate filenames
					java.nio.file.Files.write(java.nio.file.Paths.get(projectRoot + "/src/tmp/last.tmp"), new byte[0]);
				
	                // Run from src directory to ensure relative paths work.
	                // Try without cookies first: cookies expire/get invalidated by YouTube
	                // and would otherwise break every single download, not just age-restricted ones.
	                int exitCode = -1;
	                for (String[] extraArgs : new String[][] { {}, {"-m"} }) {
	                    java.util.List<String> cmdList = new java.util.ArrayList<>();
	                    cmdList.add("bash"); cmdList.add(scriptPath); cmdList.add("-d"); cmdList.add(currentUrl);
	                    for (String a : extraArgs) cmdList.add(a);

	                    ProcessBuilder pb = new ProcessBuilder(cmdList);
	                    pb.directory(new java.io.File(projectRoot, "src"));
	                    pb.redirectErrorStream(true);
	                    Process process = pb.start();

	                    java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream()));
	                    String line;
	                    while ((line = reader.readLine()) != null) {
	                        System.out.println("[miaoudeur] " + line);
	                    }

	                    exitCode = process.waitFor();
	                    System.out.println("ExitCode : " + exitCode);

	                    if (exitCode == 0) {
	                        break;
	                    }
	                    if (extraArgs.length == 0) {
	                        System.out.println("[miaoudeur] Retrying with cookies (-m) in case the video is age-restricted...");
	                    }
	                }
					
	                // Add a small delay to ensure file is fully written
	                Thread.sleep(500);

					String newlast = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(projectRoot + "/src/tmp/last.tmp"))).trim();
					
	                if (exitCode == 0 && !newlast.isEmpty()) {
						
	                    String filename = newlast;
	                    if (!filename.isEmpty()) {
	                        player.setPlayingList(true);
	                        player.addToList("assets/download/" + filename);
	                        String displayName = filename;
	                        if (displayName.startsWith("assets/download/")) {
	                            displayName = displayName.substring("assets/download/".length());
	                        }
	                        if (displayName.endsWith(".mp3")) {
	                            displayName = displayName.substring(0, displayName.length() - 4);
	                        }
	                        channel.sendMessage(displayName + " Ajouté a la liste de lecture !").queue();
						
	                        if (!player.isPlaying()) {
	                            player.play_list();
	                        }
	                    }
	                } else {
						  
    					 
	                    channel.sendMessage("Echec du téléchargement, vérifie bien l'URL. Si le problème persiste, fait une issue sur le github du projet ou bien contacte @eldercraft sur discord").queue();
	                }
	            } catch (Exception e) {
	                e.printStackTrace();
					  
    				 
	                channel.sendMessage("Echec pendant le téléchargement: " + e.getMessage() + ". Si le problème persiste, faite une issue sur le github du projet ou bien contactez @eldercraft sur discord ").queue();
	            }
	        }
	        this.downloading = false;
	    }).start();
	}


	/**
	 * Télecharge une playlist, qui sera maintenue sur la raspberry en local pour ne pas avoir a retélécharger a chaque fois
	 * @param channel le canal Discord pour envoyer les notifications
	 */	private void DownloadPlayList(MessageChannel channel, MessageReceivedEvent event) {
	    new Thread(() -> {
	        System.out.println("Le thread se lance");
	        String currentUrl = to_download_playlist;
	        if (currentUrl == null || currentUrl.trim().isEmpty()) {
	            channel.sendMessage("Aucune URL de playlist définie.").queue();
	            this.downloading = false;
	            return;
	        }
	        to_download_playlist = "";
	        try {
	            String projectRoot = System.getProperty("user.dir");
	            String scriptPath = new java.io.File(projectRoot, "src/miaoudeur.sh").getAbsolutePath();

	            // Clear last.tmp before download so success is detectable even for duplicate filenames
	            java.nio.file.Files.write(java.nio.file.Paths.get(projectRoot + "/src/tmp/last.tmp"), new byte[0]);

	            // Run from src directory to ensure relative paths work.
	            // Try without cookies first: cookies expire/get invalidated by YouTube
	            // and would otherwise break every single download, not just age-restricted ones.
	            int exitCode = -1;
	            for (String[] extraArgs : new String[][] { {}, {"-m"} }) {
	                java.util.List<String> cmdList = new java.util.ArrayList<>();
	                cmdList.add("bash"); cmdList.add(scriptPath); cmdList.add("-p"); cmdList.add(currentUrl);
	                for (String a : extraArgs) cmdList.add(a);

	                ProcessBuilder pb = new ProcessBuilder(cmdList);
	                pb.directory(new java.io.File(projectRoot, "src"));
	                pb.redirectErrorStream(true);
	                Process process = pb.start();

	                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream()));
	                String line;
	                while ((line = reader.readLine()) != null) {
	                    System.out.println("[miaoudeur] " + line);
	                }

	                exitCode = process.waitFor();
	                System.out.println("ExitCode : " + exitCode);

	                if (exitCode == 0) {
	                    break;
	                }
	                if (extraArgs.length == 0) {
	                    System.out.println("[miaoudeur] Retrying with cookies (-m) in case the playlist is age-restricted...");
	                }
	            }

	            // Add a small delay to ensure file is fully written
	            Thread.sleep(500);

	            String newlast = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(projectRoot + "/src/tmp/last.tmp"))).trim();

	            if (exitCode == 0 && !newlast.isEmpty()) {
	                String filename = newlast;
	                channel.sendMessage("Playlist téléchargée").queue();

	            } else {
	                  
    				 
	                channel.sendMessage("Echec du téléchargement, vérifie bien l'URL. Si le problème persiste, fait une issue sur le github du projet ou bien contacte @eldercraft sur discord").queue();
	            }
	        } catch (Exception e) {
	            e.printStackTrace();
				  
    			 
	            channel.sendMessage("Echec pendant le téléchargement: " + e.getMessage() + ". Si le problème persiste, faite une issue sur le github du projet ou bien contactez @eldercraft sur discord ").queue();
	        }
	        this.downloading = false;
	    }).start();
	}
}


