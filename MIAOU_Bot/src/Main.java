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



import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;

/**
 * Cette classe initialise l'instance JDA (Java Discord API) et configure le bot
 * avec les listener d'évenements.
 */
public class Main {

    int guild_ID = 492020198136872970;
    int logs_channel_ID = 1577375074732875807;

    /**
     * Lit le jeton du bot à partir d'un fichier "token.token", crée une instance JDA
     * Qui enregistre le listener qui est décrit dans la classe Bot
     *
     * @param arguments On en a pas
     * @throws Exception si une erreur se produit lors de la lecture du fichier
     *                   de jeton ou si une erreur se produit lors de l'initialisation de JDA
     */
    public static void main(String[] arguments) throws Exception
    {
        String token = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("token.token"))).trim();
        JDA api = JDABuilder.createDefault(token)
            .enableIntents(GatewayIntent.MESSAGE_CONTENT);

        MessageChannel logs_channel = getGuildById(guild_ID).getTextChannelById(logs_channel_ID);

        api.addEventListeners(new Bot(logs_channel))
            .build();
    }
    
}
