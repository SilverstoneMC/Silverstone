package net.silverstonemc.silverstoneproxy;

import static net.silverstonemc.silverstoneproxy.ConfigurationManager.FileType.USERCACHE;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.util.UuidUtils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import org.apache.commons.collections4.BidiMap;
import org.apache.commons.collections4.bidimap.DualHashBidiMap;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.serialize.SerializationException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;

public class UserManager {
    public UserManager(SilverstoneProxy instance) {
        i = instance;
    }

    public static final BidiMap<UUID, String> playerMap = new DualHashBidiMap<>();

    private final SilverstoneProxy i;

    /**
     * Get the player info (UUID, proper username) for a given username.
     * <p>
     * Note: This should be run asynchronously to avoid blocking the main thread.
     *
     * @param username The username to look up.
     * @param sender   The command sender.
     * @return The player info, or null if the player is not found.
     */
    public @Nullable BasicPlayer fetchPlayerInfo(String username, CommandSource sender) {
        // Get the cached UUID if it exists, otherwise fetch it from the Mojang API
        UUID uuid = playerMap.inverseBidiMap().entrySet().stream().filter(entry -> entry.getKey()
            .equalsIgnoreCase(username)).map(Map.Entry::getValue).findFirst().orElse(null);

        if (uuid != null) return new BasicPlayer(uuid, getUsername(uuid));

        else {
            sender.sendMessage(Component.text(
                "Fetching information for " + username + "...",
                NamedTextColor.YELLOW));

            // Fetch Bedrock UUID
            if (username.charAt(0) == '.') try (HttpClient client = HttpClient.newHttpClient()) {
                HttpRequest request = HttpRequest.newBuilder().uri(URI.create(
                        "https://api.geysermc.org/v2/utils/uuid/bedrock_or_java/" + username + "?prefix=.")).GET()
                    .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() != 200) {
                    i.logger.warn(
                        "Error fetching Bedrock UUID for username {}: Geyser returned HTTP {}",
                        username,
                        response.statusCode());
                    return null;
                }

                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                return new BasicPlayer(
                    UuidUtils.fromUndashed(json.get("id").getAsString()),
                    json.get("name").getAsString());
            } catch (Exception e) {
                i.logger.error("Error fetching Bedrock UUID for username: {}", username, e);
                return null;
            }

                // Fetch Java UUID
            else try (HttpClient client = HttpClient.newHttpClient()) {
                HttpRequest request = HttpRequest.newBuilder().uri(URI.create(
                    "https://api.mojang.com/users/profiles/minecraft/" + username)).GET().build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 404) return null;
                if (response.statusCode() != 200) {
                    i.logger.error(
                        "Error fetching Mojang UUID for username {}: Mojang returned HTTP {}",
                        username,
                        response.statusCode());
                    return null;
                }

                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                return new BasicPlayer(
                    UuidUtils.fromUndashed(json.get("id").getAsString()),
                    json.get("name").getAsString());

            } catch (Exception e) {
                i.logger.error("Error fetching Mojang UUID for username: {}", username, e);
                return null;
            }
        }
    }

    public String getUsername(UUID uuid) {
        return playerMap.get(uuid);
    }

    public void addUser(UUID uuid, String username) {
        try {
            playerMap.put(uuid, username);
            i.fileManager.files.get(USERCACHE).node("users", uuid.toString()).set(username);
            i.fileManager.save(USERCACHE);
        } catch (SerializationException e) {
            throw new RuntimeException(e);
        }
    }
}
